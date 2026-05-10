package pt.ulisboa.tecnico.cnv.complexity;

public class ComplexityRecord {
    private String requestType;
    private String paramSignature;
    private double estimatedComplexity;
    private long timestamp;

    public long nmethods, nblocks, ninsts;

    // Fractals (maxIterations also for Gray‑Scott)
    public int width, height, maxIterations;

    // Gray‑Scott
    public int size;
    public double F, K;
    public String seedMode;
    public boolean stopOnExtinction;

    // DNA
    public int minLength;
    public int seq1Length, seq2Length;
    public boolean stopOnFirst;
    
    // Default constructor (required for some frameworks)
    public ComplexityRecord() {}
    
    // Constructor with all fields
    public ComplexityRecord(String requestType, String paramSignature, 
                           double estimatedComplexity, long timestamp) {
        this.requestType = requestType;
        this.paramSignature = paramSignature;
        this.estimatedComplexity = estimatedComplexity;
        this.timestamp = timestamp;
    }
    
    // Convenience constructor without timestamp (uses current time)
    public ComplexityRecord(String requestType, String paramSignature, 
                           double estimatedComplexity) {
        this(requestType, paramSignature, estimatedComplexity, System.currentTimeMillis());
    }
    
    // Getters and setters
    public String getRequestType() {
        return requestType;
    }
    
    public void setRequestType(String requestType) {
        this.requestType = requestType;
    }
    
    public String getParamSignature() {
        return paramSignature;
    }
    
    public void setParamSignature(String paramSignature) {
        this.paramSignature = paramSignature;
    }
    
    public double getEstimatedComplexity() {
        return estimatedComplexity;
    }
    
    public void setEstimatedComplexity(double estimatedComplexity) {
        this.estimatedComplexity = estimatedComplexity;
    }
    
    public long getTimestamp() {
        return timestamp;
    }
    
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String toCsvKey() {
        // requestType, width, height, maxIterations, size, F, K, seedMode, stopOnExtinction, minLength, seq1Length, seq2Length, stopOnFirst, nmethods, nblocks, ninsts
        switch (requestType.toLowerCase()) {
            case "fractals":
                return String.format("%s,%d,%d,%d,null,null,null,null,null,null,null,null,null,%d,%d,%d",
                        requestType, width, height, maxIterations, nmethods, nblocks, ninsts);
            case "grayscott":
                return String.format("%s,null,null,%d,%d,%.6f,%.6f,%s,%b,null,null,null,null,%d,%d,%d",
                        requestType, maxIterations, size, F, K, seedMode, stopOnExtinction, nmethods, nblocks, ninsts);
            case "dna":
                return String.format("%s,null,null,null,null,null,null,null,null,%d,%d,%d,%b,%d,%d,%d",
                        requestType, minLength, seq1Length, seq2Length, stopOnFirst, nmethods, nblocks, ninsts);
            default:
                return "";
        }
    }

    public void reset() {
        // TODO: check if more is needed to reset
        nmethods = 0;
        nblocks = 0;
        ninsts = 0;
    }
}