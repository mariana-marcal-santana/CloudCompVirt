package pt.ulisboa.tecnico.cnv.javassist.tools;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import javassist.CannotCompileException;
import javassist.CtBehavior;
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

    // print statistics to file
    public static void printStatistics(String requestInfo) {
        long tid = Thread.currentThread().getId();

        ComplexityRecord cr = threadComplexityRecords.get(tid);
        if (cr == null) {
            System.out.println("No ComplexityRecord found for thread " + tid);
            return;
        }

        Statistics jsonOutput = new Statistics(tid, requestInfo, m);
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        String json = gson.toJson(jsonOutput);

        try {
            File dir = new File("statistics");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            String filename = "statistics" + "/req-" + tid + ".json";
            try (FileWriter writer = new FileWriter(filename)) {
                writer.write(json);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    @Override
    protected void transform(CtBehavior behavior) throws Exception {
        super.transform(behavior);
        behavior.insertAfter(String.format("%s.incBehavior(\"%s\");", WorkloadAnalyser.class.getName(), behavior.getLongName()));

        if (behavior.getName().equals("main")) {
            behavior.insertAfter(String.format("%s.printStatistics();", WorkloadAnalyser.class.getName()));
        }
    }
    
    @Override
    protected void transform(AbstractJavassistTool.BasicBlock block) throws CannotCompileException {
        super.transform(block);
        block.behavior.insertAt(block.line, String.format("%s.incBasicBlock(%s, %s);", WorkloadAnalyser.class.getName(), block.getPosition(), block.getLength()));
    }

    public static Map<Long, ComplexityRecord> getThreadComplexityRecords() {
        return threadComplexityRecords;
    }
}
