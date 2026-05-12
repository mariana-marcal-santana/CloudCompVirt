package pt.ulisboa.tecnico.cnv.javassist.tools;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javassist.CannotCompileException;
import javassist.CtBehavior;
import javassist.bytecode.BadBytecode;
import pt.ulisboa.tecnico.cnv.complexity.ComplexityRecord;

// ICount from Lab but with threads

public class WorkloadAnalyser extends CodeDumper {

    private static Map<Long, ComplexityRecord> threadComplexityRecords = new ConcurrentHashMap<>();

    public WorkloadAnalyser(List<String> packageNameList, String writeDestination) {
        super(packageNameList, writeDestination);
    }

    public static void resetComplexityRecordsForCurrentThread() {
        long tid = Thread.currentThread().getId();
        threadComplexityRecords.putIfAbsent(tid, new ComplexityRecord());
        ComplexityRecord cr = threadComplexityRecords.get(tid);
        cr.reset();
    }

    public static void incBasicBlock(int position, int length) {
        long tid = Thread.currentThread().getId();
        threadComplexityRecords.putIfAbsent(tid, new ComplexityRecord());

        ComplexityRecord cr = threadComplexityRecords.get(tid);
        cr.nblocks++;
        cr.ninsts += length;
    }

    public static void incBehavior(String name) {
        long tid = Thread.currentThread().getId();
        threadComplexityRecords.putIfAbsent(tid, new ComplexityRecord());

        ComplexityRecord cr = threadComplexityRecords.get(tid);
        cr.nmethods++;
    }

    @Override
    protected void transform(CtBehavior behavior) throws Exception {
        super.transform(behavior);
        behavior.insertAfter(String.format("%s.incBehavior(\"%s\");", WorkloadAnalyser.class.getName(), behavior.getLongName()));
        
        // if (behavior.getName().equals("main")) {
        //     behavior.insertAfter(String.format("%s.printStatistics();", WorkloadAnalyser.class.getName()));
        // }
    }
    
    @Override
    protected void transform(AbstractJavassistTool.BasicBlock block) throws CannotCompileException {
        super.transform(block);
        
        // count weighted cost
        try {
            int blockWeight = computeBlockWeight(block);
            String weightedCode = String.format("%s.incWeightedCost(%d);", WorkloadAnalyser.class.getName(), blockWeight);
            block.behavior.insertAt(block.getPosition(), weightedCode);
        } catch (BadBytecode e) {
            e.printStackTrace();
        }
        
        // count nblocks and ninsts
        block.behavior.insertAt(block.getPosition(), 
            String.format("%s.incBasicBlock(%s, %s);", WorkloadAnalyser.class.getName(), block.getPosition(), block.getLength()));
    }
    
    public static Map<Long, ComplexityRecord> getThreadComplexityRecords() {
        return threadComplexityRecords;
    }

    // write statistics to correspondent file
    public static void printStatistics(String requestInfo) {
        long tid = Thread.currentThread().getId();

        ComplexityRecord cr = threadComplexityRecords.get(tid);
        if (cr == null) {
            System.out.println("No ComplexityRecord found for thread " + tid);
            return;
        }

        try {
            File file = new File("complexity/complexities.csv");
            boolean writeHeader = !file.exists() || file.length() == 0;
            String header = "requestType, width, height, maxIterations, size, F, K, seedMode, stopOnExtinction, minLength, seq1Length, seq2Length, stopOnFirst, nmethods, nblocks, ninsts, weightedCost\n";
            
            try (FileWriter writer = new FileWriter(file, true)) {
                if (writeHeader) { writer.write(header); }
                writer.write(cr.toCsvKey().replace("null", "-") + "\n");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void incWeightedCost(int weight) {
        long tid = Thread.currentThread().getId();
        threadComplexityRecords.putIfAbsent(tid, new ComplexityRecord());
        ComplexityRecord cr = threadComplexityRecords.get(tid);
        cr.weightedCost += weight;
    }
}
