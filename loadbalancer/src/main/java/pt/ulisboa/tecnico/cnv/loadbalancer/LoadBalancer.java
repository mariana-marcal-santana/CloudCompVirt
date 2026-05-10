package pt.ulisboa.tecnico.cnv.loadbalancer;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;
//import software.amazon.awssdk.services.ec2.Ec2Client;
// import software.amazon.awssdk.services.lambda.LambdaClient;
// import software.amazon.awssdk.services.lambda.model.InvokeRequest;
// import software.amazon.awssdk.services.lambda.model.InvokeResponse;
//import com.amazonaws.services.ec2.*;
// import com.amazonaws.services.ec2.model.*;
//import software.amazon.awssdk.core.SdkBytes;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import pt.ulisboa.tecnico.cnv.complexity.Complexity;
import pt.ulisboa.tecnico.cnv.complexity.ComplexityRecord;
import pt.ulisboa.tecnico.cnv.complexity.MetricsStorage;
//import pt.ulisboa.tecnico.cnv.autoscaler.AutoScaler;
import pt.ulisboa.tecnico.cnv.common.URLHelper;

public class LoadBalancer {

    private static final int LB_PORT = 8080;
    private static final int WORKER_PORT = 8000;
    private static final double EC2_LAMBDA_THRESHOLD = 1_000_000.0; // complexity threshold
    
    // Components
    private final MetricsStorage metricsStorage;
    private final AutoScaler autoScaler;
    // private final LambdaClient lambdaClient;
    private final HttpClient httpClient;
    
    // Worker management
    private final List<WorkerInfo> ec2Workers = new CopyOnWriteArrayList<>();
    private final Map<String, AtomicInteger> workerLoads = new ConcurrentHashMap<>();
    
    public LoadBalancer() {
        this.metricsStorage = new MetricsStorage();
        // this.lambdaClient = LambdaClient.create();
        this.httpClient = HttpClient.newHttpClient();
        this.autoScaler = new AutoScaler(this, ec2Workers, workerLoads);
        
        // Start auto-scaler in background
        new Thread(autoScaler).start();
        
        startHealthChecker();
    }
    
    public static void main(String[] args) throws Exception {
        LoadBalancer lb = new LoadBalancer();
        HttpServer server = HttpServer.create(new InetSocketAddress(LB_PORT), 0);
        server.createContext("/", lb.new RequestHandler());
        server.createContext("/status", lb.new StatusHandler());
        server.setExecutor(Executors.newCachedThreadPool());
        server.start();
        System.out.println("Load Balancer started on port " + LB_PORT);
    }
    
    private class RequestHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            String query = exchange.getRequestURI().getRawQuery();
            
            // Handle CORS
            exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            
            try {
                // estimate complexity (from historical data or heuristic)
                double estimatedComplexity = Complexity.estimateComplexity(query, path);
                System.out.printf("Request: %s, Estimated complexity: %.2f%n", path, estimatedComplexity);
                
                // decide routing strategy
                String response;
                long startTime = System.nanoTime();
                
                if (estimatedComplexity < EC2_LAMBDA_THRESHOLD && !ec2Workers.isEmpty()) {
                    // Route to EC2 worker (cheaper for simple requests)
                    response = routeToEC2Worker(URLHelper.extractRequestType(path), query);
                } 
                // else {
                //     // Route to Lambda (faster startup for complex requests)
                //     response = routeToLambda(URLHelper.extractRequestType(path), URLHelper.queryToMap(query));
                // }
                
                long latency = System.nanoTime() - startTime;
                System.out.printf("Request completed in %d ms%n", latency / 1_000_000);
                
                // Send response
                exchange.sendResponseHeaders(200, response.length());
                OutputStream os = exchange.getResponseBody();
                os.write(response.getBytes());
                os.close();
                
            } catch (Exception e) {
                e.printStackTrace();
                String error = "{\"error\":\"" + e.getMessage() + "\"}";
                exchange.sendResponseHeaders(500, error.length());
                exchange.getResponseBody().write(error.getBytes());
                exchange.getResponseBody().close();
            }
        }
    }
    
    private String routeToEC2Worker(String requestType, String query) throws Exception {
        // Select least loaded worker
        WorkerInfo worker = selectWorker();
        if (worker == null) {
            // Fallback to Lambda if no workers available
            return "{\"error\":\"No workers available\"}";
        }
        
        // Increment load counter
        workerLoads.get(worker.ip).incrementAndGet();
        
        try {
            // Forward request to worker
            String url = String.format("http://%s:%d/%s?%s", 
                worker.ip, WORKER_PORT, requestType, query != null ? query : "");
            
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();
            
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            
            // TODO : verificar -> acho que os CRs não vao ser guardados aqui mas sim pelo WorkloadAnalyser quando este é chamado nos handlers 
            // // Extract complexity from response header (set by worker)
            // String complexityStr = response.headers().firstValue("X-Complexity").orElse("0");
            
            // // Store complexity using the constructor
            // if (!"0".equals(complexityStr)) {
            //     double complexity = Double.parseDouble(complexityStr);
            //     Map<String, String> params = URLHelper.queryToMap(query);
            //     String paramSignature = URLHelper.createParamSignature(params);
                
            //     // Using the convenience constructor (auto-sets timestamp)
            //     ComplexityRecord record = new ComplexityRecord(
            //         requestType,
            //         paramSignature,
            //         complexity
            //     );
                
            //     metricsStorage.add(record);
            //     System.out.printf("Worker %s returned and stored complexity: %.2f for %s%n", 
            //         worker.ip, complexity, requestType);
            // }
            
            return response.body();
            
        } finally {
            // Decrement load counter
            workerLoads.get(worker.ip).decrementAndGet();
        }
    }

    // private String routeToLambda(String requestType, Map<String, String> params) {
    //     try {
    //         String functionName = String.format("arn:aws:lambda:us-east-1:ACCOUNT:function:nature-%s", requestType);
    //         String payload = new com.google.gson.Gson().toJson(params);
            
    //         InvokeRequest invokeRequest = InvokeRequest.builder()
    //             .functionName(functionName)
    //             .payload(SdkBytes.fromUtf8String(payload))
    //             .build();
            
    //         InvokeResponse response = lambdaClient.invoke(invokeRequest);
    //         String result = response.payload().asUtf8String();
            
    //         // Parse complexity from Lambda response
    //         try {
    //             com.google.gson.JsonObject jsonResponse = new com.google.gson.Gson().fromJson(
    //                 result, com.google.gson.JsonObject.class);
                
    //             if (jsonResponse.has("complexity")) {
    //                 double complexity = jsonResponse.get("complexity").getAsDouble();
    //                 String paramSignature = URLHelper.createParamSignature(params);
                    
    //                 // Using the constructor with all fields explicitly
    //                 ComplexityRecord record = new ComplexityRecord(
    //                     requestType,
    //                     paramSignature,
    //                     complexity,
    //                     System.currentTimeMillis()
    //                 );
                    
    //                 metricsStorage.storeComplexity(record);
    //                 System.out.printf("Lambda returned and stored complexity: %.2f for %s%n", 
    //                     complexity, requestType);
    //             }
    //         } catch (Exception e) {
    //             System.out.println("Could not extract complexity from Lambda response: " + e.getMessage());
    //         }
            
    //         return result;
            
    //     } catch (Exception e) {
    //         e.printStackTrace();
    //         return "{\"error\":\"Lambda invocation failed: " + e.getMessage() + "\"}";
    //     }
    // }
    
    private WorkerInfo selectWorker() {
        // TODO: implement an heuristic (?) currently selects least loaded worker
        return ec2Workers.stream()
            .min(Comparator.comparingInt(w -> workerLoads.getOrDefault(w.ip, new AtomicInteger(0)).get()))
            .orElse(null);
    }
    
    /**
     * Register a new EC2 worker (called by AutoScaler)
     */
    public void addWorker(String ip) {
        if (ec2Workers.stream().noneMatch(w -> w.ip.equals(ip))) {
            ec2Workers.add(new WorkerInfo(ip));
            workerLoads.put(ip, new AtomicInteger(0));
            System.out.printf("Added worker: %s (total: %d)%n", ip, ec2Workers.size());
        }
    }
    
    /**
     * Remove a worker (called by AutoScaler or health checker)
     */
    public void removeWorker(String ip) {
        ec2Workers.removeIf(w -> w.ip.equals(ip));
        workerLoads.remove(ip);
        System.out.printf("Removed worker: %s (total: %d)%n", ip, ec2Workers.size());
    }
    
    // periodically verifies workers are alive
    private void startHealthChecker() {
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
        scheduler.scheduleAtFixedRate(() -> {
            List<WorkerInfo> deadWorkers = new ArrayList<>();
            
            for (WorkerInfo worker : ec2Workers) {
                try {
                    String url = String.format("http://%s:%d/status", worker.ip, WORKER_PORT);
                    HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .GET()
                        .timeout(java.time.Duration.ofSeconds(5))  // Add timeout
                        .build();
                    HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                    
                    if (response.statusCode() != 200) {
                        deadWorkers.add(worker);
                    }
                } catch (Exception e) {
                    System.out.printf("Health check failed for worker %s: %s%n", worker.ip, e.getMessage());
                    deadWorkers.add(worker);
                }
            }
            
            for (WorkerInfo worker : deadWorkers) {
                removeWorker(worker.ip);
            }
        }, 10, 10, TimeUnit.SECONDS);
    }
    
    private class StatusHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String status = String.format(
                "{\"activeWorkers\": %d, \"workerLoads\": %s}",
                ec2Workers.size(),
                workerLoads.toString()
            );
            exchange.sendResponseHeaders(200, status.length());
            exchange.getResponseBody().write(status.getBytes());
            exchange.getResponseBody().close();
        }
    }
    
    static class WorkerInfo {
        String ip;
        long startTime;
        
        WorkerInfo(String ip) {
            this.ip = ip;
            this.startTime = System.currentTimeMillis();
        }
    }
}