package pt.ulisboa.tecnico.cnv.autoscaler;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

//import com.amazonaws.services.ec2.model.Instance;

public class HealthMonitor implements Runnable {

    private static final int MAX_FAILURES = 3;
    private static final Duration CHECK_INTERVAL = Duration.ofSeconds(60);

    private final Set<String> healthyInstances = ConcurrentHashMap.newKeySet();
    private final Map<String, Integer> failureCounter = new ConcurrentHashMap<>();

    private final LoadBalancer loadBalancer;

    public HealthMonitor(LoadBalancer loadBalancer) {
        this.loadBalancer = loadBalancer;
    }

    @Override
    public void run() {

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();

        while (true) {

            List<Instance> runningInstances = getRunningInstances(); // placeholder

            if (runningInstances.isEmpty()) {
                resetState();
            } else {

                Set<String> activeIps = new HashSet<>();

                for (Instance instance : runningInstances) {

                    String ip = instance.getIp();
                    activeIps.add(ip);
                    boolean isHealthy = checkHealth(client, ip);

                    if (isHealthy) {
                        healthyInstances.add(ip);
                        failureCounter.remove(ip);
                        // TODO add to instance registry
                    } else {
                        int currentFails = failureCounter.getOrDefault(ip, 0) + 1;
                        failureCounter.put(ip, currentFails);
                        
                        if (healthyInstances.contains(ip) && currentFails < MAX_FAILURES) {
                            // TODO add to instance registry as unhealthy
                            System.out.println("TODO");
                        }
                        else  {
                            healthyInstances.remove(ip);
                            // TODO remove from instance registry
                        }          
                    }
                }

                // remove IPs that no longer exist
                healthyInstances.retainAll(activeIps);
                failureCounter.keySet().retainAll(activeIps);
            }

            try {
                Thread.sleep(CHECK_INTERVAL.toMillis());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private boolean checkHealth(HttpClient client, String ip) {
        // TODO se estivermos a testar localmente, return true
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://" + ip + ":8000/test"))
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() == 200;
        } catch (Exception e) {
            logger.warning("Health check failed for " + ip + ": " + e.getMessage());
            return false;
        }
    }

    private void resetState() {
        healthyInstances.clear();
        failureCounter.clear();
        // TODO clear instance registry
    }

    // placeholder TODO remove
    private List<Instance> getRunningInstances() {
        return List.of();
    }
}