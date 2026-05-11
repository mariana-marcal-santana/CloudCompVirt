package pt.ulisboa.tecnico.cnv.complexity;

public class ComplexityCollector {
    private static final ThreadLocal<ComplexityRecord> currentRecord = new ThreadLocal<>();

    public static void startRequest(String requestType, String paramSignature) {
        ComplexityRecord record = new ComplexityRecord(requestType, paramSignature, 0.0);
        currentRecord.set(record);
    }

    public static ComplexityRecord getCurrentRecord() {
        return currentRecord.get();
    }

    public static void setComplexity(double complexity) {
        ComplexityRecord rec = currentRecord.get();
        if (rec != null) {
            rec.setEstimatedComplexity(complexity);
        }
    }

    public static void endRequestAndStore(ComplexityStorage storage) {
        ComplexityRecord rec = currentRecord.get();
        if (rec != null && rec.getEstimatedComplexity() > 0) {
            storage.add(rec);
        }
        currentRecord.remove();
    }
}