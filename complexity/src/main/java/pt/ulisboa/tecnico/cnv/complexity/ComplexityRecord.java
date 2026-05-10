package pt.ulisboa.tecnico.cnv.complexity;

public class ComplexityRecord {
    private String requestType;
    private String paramSignature;
    private double estimatedComplexity;
    private long timestamp;

    public long nmethods;
    public long nblocks;
    public long ninsts;
    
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

    // private void toString() {
    //     return "Complexity Record " + requestKey; // TODO: also print estimated and true complexity
    // }
}