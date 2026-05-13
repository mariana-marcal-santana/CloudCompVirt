package pt.ulisboa.tecnico.cnv.autoscaler;

public class InstanceRecord {
    private String id;
    private long requests = 0;
    private Double cost = 0.0;
    private boolean isTerminating = false;

    public InstanceRecord(String id){
        this.id = id;
    }

    public synchronized String getID() {
        return this.id;
    }
    
    public synchronized Double getCost() {
        return this.cost;
    }
    
    public synchronized void setCost(Double cost) {
        this.cost = cost;
    }
    
    public synchronized boolean getisTerminating() {
        return this.isTerminating;
    }
    
    
    public synchronized long getRequests() {
        return this.requests;
    }

    public synchronized void waitForRequestsToTerminate() {
        this.isTerminating = true;
        while (requests > 0) {
            try {
                wait();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
    
}
