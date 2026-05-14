package pt.ulisboa.tecnico.cnv.autoscaler;

import java.io.ObjectInputFilter.Config;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import com.amazonaws.services.ec2.model.Instance;

public class AutoScaler implements Runnable{

    private final EC2Handler ec2Handler = new EC2Handler();
    private final CloudWatchMetrics metrics = new CloudWatchMetrics();
    
    @Override
    public void run() {
        try{
            List<Instance> instances = EC2Handler.getInstances();
            if (instances.isEmpty()){
                ec2Handler.launchInstances(1);
                Thread.sleep(10000);
            }else{
                for (Instance instance : instances){
                    InstanceRecords.addRecord(instance.getPrivateIpAddress(), instance.getInstanceId());
                }
            }
            while(true){
                instances = EC2Handler.getInstances();
                double totalCpu = 0.0;
                int nonZeroCounter = 0;
                
                for (Instance instance : instances) {
                    double cpu = metrics.getAverageCPU(instance.getInstanceId());
                    if (cpu > 0.0){
                        totalCpu += cpu;
                        nonZeroCounter++;
                    }
                    
                }
                double avgCPU = (nonZeroCounter == 0) ? 0.0 : totalCpu / nonZeroCounter;

                List<String> instanceIdsByCpu = instances.stream()
                        .sorted((i1, i2) -> Double.compare(
                                metrics.getAverageCPU(i1.getInstanceId()),
                                metrics.getAverageCPU(i2.getInstanceId())))
                        .map(Instance::getInstanceId)
                        .collect(Collectors.toList());

                int numberOfInstances = instances.size();


                if (avgCPU > 75.0 && numberOfInstances < 8){
                    double ratio = avgCPU / 60;        // e.g. 80/40 = 2.0
                    int desired = (int) Math.ceil(numberOfInstances * ratio);   // e.g. 4 * 2.0 = 8
                    int toAdd = Math.min(desired - numberOfInstances, 8 - numberOfInstances);
                    ec2Handler.launchInstances(toAdd);
                } else if (avgCPU < 15 && numberOfInstances > 1) {
                    
                    double underload = (20 - avgCPU) / 20;
                    underload = Math.min(underload, 1.0);

                    int maxRemovable = numberOfInstances - 1;
                    
                    int instancesToTerminate = (int) Math.min(maxRemovable,
                        Math.round(numberOfInstances * underload * 0.3));
                    ec2Handler.terminateInstances(instanceIdsByCpu.subList(0, instancesToTerminate));
                } else if (numberOfInstances <1) {
                    ec2Handler.launchInstances(1);
                } else if (numberOfInstances > 8) {
                    ec2Handler.terminateInstances(instanceIdsByCpu.subList(1, numberOfInstances));
                }else{
                    System.out.println("No scaling");
                    Thread.sleep(10000);
                }

            }
            }catch (Exception e) {
            e.printStackTrace();
        } 
    }
}
