package pt.ulisboa.tecnico.cnv.complexity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ComplexityStorage {
    
    //TODO: in the future DymanoDB instance, for now just a collection of ComplexityRecords

    private static ComplexityStorage instance;
    private final List<ComplexityRecord> complexityRecords = Collections.synchronizedList(new ArrayList<>());

    public ComplexityStorage() {}

    // thread-safe synchronized access
    public static synchronized ComplexityStorage getInstance() {
        if (instance == null) instance = new ComplexityStorage();
        return instance;
    }

    public void add(ComplexityRecord complexityRecord) {
        complexityRecords.add(complexityRecord);
    }

    public ComplexityRecord getLatestComplexity(String requestType, String paramSignature) {
        synchronized (complexityRecords) {
            ComplexityRecord latest = null;
            for (ComplexityRecord r : complexityRecords) {
                if (r.getRequestType().equals(requestType) && r.getParamSignature().equals(paramSignature)) {
                    if (latest == null || r.getTimestamp() > latest.getTimestamp()) {
                        latest = r;
                    }
                }
            }
            return latest;
        }
    }

}