package pt.ulisboa.tecnico.cnv.complexity;

public class ComplexityRecord {
    private String requestType;
    private String paramSignature;
    private double complexity;
    private long timestamp;

    public long nmethods, nblocks, ninsts, weightedCost;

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
                           double complexity, long timestamp) {
        this.requestType = requestType;
        this.paramSignature = paramSignature;
        this.complexity = complexity;
        this.timestamp = timestamp;
    }
    
    // Convenience constructor without timestamp (uses current time)
    public ComplexityRecord(String requestType, String paramSignature, 
                           double complexity) {
        this(requestType, paramSignature, complexity, System.currentTimeMillis());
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
    
    public double getComplexity() {
        return complexity;
    }
    
    public void setComplexity(double complexity) {
        this.complexity = complexity;
    }
    
    public long getTimestamp() {
        return timestamp;
    }
    
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public void setWidth(int width) {
        this.width = width;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public void setMaxIterations(int maxIterations) {
        this.maxIterations = maxIterations;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public void setF(double f) {
        F = f;
    }

    public void setK(double k) {
        K = k;
    }

    public void setSeedMode(String seedMode) {
        this.seedMode = seedMode;
    }

    public void setStopOnExtinction(boolean stopOnExtinction) {
        this.stopOnExtinction = stopOnExtinction;
    }

    public void setMinLength(int minLength) {
        this.minLength = minLength;
    }

    public void setSeq1Length(int seq1Length) {
        this.seq1Length = seq1Length;
    }

    public void setSeq2Length(int seq2Length) {
        this.seq2Length = seq2Length;
    }

    public void setStopOnFirst(boolean stopOnFirst) {
        this.stopOnFirst = stopOnFirst;
    }

    public void setFractalsParams(int width, int height, int maxIterations) {
        this.width = width;
        this.height = height;
        this.maxIterations = maxIterations;
    }

    public void setGrayscottParams(int size, int maxIterations, double F, double K, String seedMode, boolean stopOnExtinction) {
        this.size = size;
        this.maxIterations = maxIterations;
        this.F = F;
        this.K = K;
        this.seedMode = seedMode;
        this.stopOnExtinction = stopOnExtinction;
    }

    public void setDnaParams(int minLength, int seq1Length, int seq2Length, boolean stopOnFirst) {
        this.minLength = minLength;
        this.seq1Length = seq1Length;
        this.seq2Length = seq2Length;
        this.stopOnFirst = stopOnFirst;
    }

    public String toCsvKey() {
        // requestType, width, height, maxIterations, size, F, K, seedMode, stopOnExtinction, minLength, seq1Length, seq2Length, stopOnFirst, nmethods, nblocks, ninsts
        switch (requestType.toLowerCase()) {
            case "fractals":
                return String.format("%s,%d,%d,%d,null,null,null,null,null,null,null,null,null,%d,%d,%d,%d",
                        requestType, width, height, maxIterations, nmethods, nblocks, ninsts, weightedCost);
            case "grayscott":
                return String.format("%s,null,null,%d,%d,%.6f,%.6f,%s,%b,null,null,null,null,%d,%d,%d,%d",
                        requestType, maxIterations, size, F, K, seedMode, stopOnExtinction, nmethods, nblocks, ninsts, weightedCost);
            case "dna":
                return String.format("%s,null,null,null,null,null,null,null,null,%d,%d,%d,%b,%d,%d,%d, %d",
                        requestType, minLength, seq1Length, seq2Length, stopOnFirst, nmethods, nblocks, ninsts, weightedCost);
            default:
                return "";
        }
    }

    public void reset() {
        nmethods = 0;
        nblocks = 0;
        ninsts = 0;
        weightedCost = 0;
    }
}