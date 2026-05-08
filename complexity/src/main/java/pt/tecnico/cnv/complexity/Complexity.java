package pt.ulisboa.tecnico.cnv.complexity;

public static class Complexity {
    
    public estimateComplexity(String query, String path) {

        Map<String, String> params = URLHelper.queryToMap(query);
        String requestType = URLHelper.extractRequestType(path); // "fractals", "dna", "grayscott"

        String paramSignature = URLHelper.createParamSignature(params);
        
        // Query DynamoDB for similar past requests
        ComplexityRecord record = metricsStorage.getLatestComplexity(requestType, paramSignature);
        
        if (record != null) {
            // Use historical complexity
            return record.getEstimatedComplexity();
        }
        
        // Fallback: heuristic based on parameters
        return heuristicComplexity(requestType, params);
    }
    
    /**
     * Heuristic when no historical data exists
     */
    private double heuristicComplexity(String requestType, Map<String, String> params) {
        switch (requestType) {
            case "fractals":
                int width = Integer.parseInt(params.getOrDefault("width", "800"));
                int height = Integer.parseInt(params.getOrDefault("height", "600"));
                int iterations = Integer.parseInt(params.getOrDefault("iterations", "100"));
                return width * height * iterations / 1000.0;
                
            case "grayscott":
                int size = Integer.parseInt(params.getOrDefault("size", "256"));
                int maxIter = Integer.parseInt(params.getOrDefault("maxIterations", "5000"));
                return size * size * maxIter / 1000.0;
                
            case "dna":
                String seq1 = params.getOrDefault("sequence1", "");
                String seq2 = params.getOrDefault("sequence2", "");
                return seq1.length() * seq2.length() / 1000.0;
                
            default:
                return 1000.0;
        }
    }   
}
