package pt.ulisboa.tecnico.cnv.cloudwatch;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.auth.DefaultAWSCredentialsProviderChain;
import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.services.cloudwatch.AmazonCloudWatch;
import com.amazonaws.services.cloudwatch.AmazonCloudWatchClientBuilder;
import com.amazonaws.services.cloudwatch.model.Datapoint;
import com.amazonaws.services.cloudwatch.model.Dimension;
import com.amazonaws.services.cloudwatch.model.GetMetricStatisticsRequest;

public class CloudWatchMetrics {
private final AmazonCloudWatch cloudWatch;

public CloudWatch() {
        cloudWatch = AmazonCloudWatchClientBuilder.standard()
                        .withRegion("us-east-1")
                        .withCredentials(DefaultAWSCredentialsProviderChain.getInstance())
                        .build();
}

    public double getAverageCPU(String instanceId) {
        Instant end = Instant.now().minusSeconds(120); 
        Instant start = end.minusSeconds(300);

        Dimension dim = new Dimension().withName("InstanceId").withValue(instanceId);
        GetMetricStatisticsRequest req = new GetMetricStatisticsRequest()
                .withStartTime(Date.from(start))
                .withEndTime(Date.from(end))
                .withPeriod(60)
                .withNamespace("AWS/EC2")
                .withMetricName("CPUUtilization")
                .withStatistics("Average")
                .withDimensions(dim);

        List<Datapoint> datapoints = cloudWatch.getMetricStatistics(req).getDatapoints();

        double cpuAvg = datapoints.stream().mapToDouble(Datapoint::getAverage).average().orElse(0.0);

        return cpuAvg
    }
}
