package pt.ulisboa.tecnico.cnv.common;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class URLHelper {

    public static String extractRequestType(String path) {
        if (path.contains("fractals")) return "fractals";
        if (path.contains("dna")) return "dna";
        if (path.contains("grayscott")) return "grayscott";
        return "unknown";
    }
    
    public static String createParamSignature(Map<String, String> params) {
        List<String> sortedKeys = new ArrayList<>(params.keySet());
        Collections.sort(sortedKeys);
        StringBuilder sb = new StringBuilder();
        for (String key : sortedKeys) {
            sb.append(key).append("=").append(params.get(key)).append(":");
        }
        return sb.toString();
    }
    
    public static Map<String, String> queryToMap(String query) {
        Map<String, String> result = new HashMap<>();
        if (query == null) return result;
        
        for (String param : query.split("&")) {
            String[] entry = param.split("=");
            if (entry.length > 1) {
                result.put(entry[0], entry[1]);
            } else {
                result.put(entry[0], "");
            }
        }
        return result;
    }
}
