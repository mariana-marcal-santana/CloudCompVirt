package pt.ulisboa.tecnico.cnv.complexity;

import java.util.Map;
import pt.ulisboa.tecnico.cnv.common.URLHelper;

public class Complexity {

    public static double estimateComplexity(String query, String path) {
        Map<String, String> params = URLHelper.queryToMap(query);
        String requestType = URLHelper.extractRequestType(path);
        String paramSignature = URLHelper.createParamSignature(params);

        // Usar o singleton do ComplexityStorage (está no mesmo pacote)
        // ComplexityRecord record = ComplexityStorage.getInstance().getLatestComplexity(requestType, paramSignature);

        // if (record != null) {
        //     return record.getEstimatedComplexity();
        // }

        // TODO: se não tivermos muitas workloads com as quais comparar -> fallback na heurística / se tivermos estimar 

        return heuristicComplexity(requestType, params);
    }

    private static double heuristicComplexity(String requestType, Map<String, String> params) {
        switch (requestType) {
            case "fractals":
                int width = Integer.parseInt(params.getOrDefault("width", "800"));
                int height = Integer.parseInt(params.getOrDefault("height", "600"));
                int iterations = Integer.parseInt(params.getOrDefault("iterations", "100"));
                return width * height * iterations / 1000.0;
            case "grayscott":
                int size = Integer.parseInt(params.getOrDefault("size", "256"));
                int maxIter = Integer.parseInt(params.getOrDefault("maxIterations", "5000"));
                return (double) size * size * maxIter / 1000.0;
            case "dna":
                String seq1 = params.getOrDefault("sequence1", "");
                String seq2 = params.getOrDefault("sequence2", "");
                return (double) seq1.length() * seq2.length() / 1000.0;
            default:
                return 1000.0;
        }
    }
}