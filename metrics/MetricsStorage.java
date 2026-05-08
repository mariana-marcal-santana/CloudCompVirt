package pt.ulisboa.tecnico.cnv.metrics;

import java.util.*;

public class MetricsStorage {

    //TODO: in the future DymanoDB instance, for now just a collection of ComplexityRecords

    List<ComplexityRecord> complexityRecords = new ArrayList<ComplexityRecord>();

    public void add(ComplexityRecord complexityRecord) {
        complexityRecords.add(complexityRecord);
    }
}
