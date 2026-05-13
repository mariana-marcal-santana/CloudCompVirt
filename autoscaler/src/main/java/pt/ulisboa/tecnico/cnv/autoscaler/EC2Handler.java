package pt.ulisboa.tecnico.cnv.autoscaler;

import com.amazonaws.auth.DefaultAWSCredentialsProviderChain;
import com.amazonaws.services.ec2.AmazonEC2;
import com.amazonaws.services.ec2.AmazonEC2ClientBuilder;
import com.amazonaws.services.ec2.model.*;

import java.io.InputStream;
import java.util.*;

public class EC2Handler {

    private final AmazonEC2 ec2;

    public EC2Handler() {
        this.ec2 = AmazonEC2ClientBuilder.standard()
                .withRegion("us-east-1")
                .withCredentials(DefaultAWSCredentialsProviderChain.getInstance())
                .build();
    }

    public List<Instance> getInstances() {
        if (ec2 == null) {
            System.out.println("AmazonEC2 not initialized.");
            return Collections.emptyList();
        }

        DescribeInstancesRequest request = new DescribeInstancesRequest()
                .withFilters(new Filter("tag:autoscaler").withValues("cnv"));

        List<Instance> running = new ArrayList<>();
        for (Reservation reservation : ec2.describeInstances(request).getReservations()) {
            for (Instance instance : reservation.getInstances()) {
                if ("running".equals(instance.getState().getName())) {
                    running.add(instance);
                }
            }
        }
        return running;
    }

    public void launchInstances(int instanceNumber) throws Exception {
        InputStream input = EC2Handler.class.getClassLoader().getResourceAsStream("setup.sh");
        if (input == null) {
            throw new IllegalStateException("setup.sh not found in resources.");
        }

        String userData = Base64.getEncoder().encodeToString(input.readAllBytes());

       RunInstancesRequest request = new RunInstancesRequest()
                // TODO: fazer uma image e pôr o ID dela aqui ou ir buscar dinamicamente é como preferirem
                //.withImageId(TBD)
                // t2.micro é o do free tier
                .withInstanceType("t2.micro")
                .withMinCount(instanceNumber )
                .withMaxCount(instanceNumber)
                // TODO: usar o keyname ou nao, é mais uma questão de debugging
                //.withKeyName(TBD)
                .withSecurityGroupIds(getSecurityGroupId())
                .withSubnetId(getSubnetId())
                .withUserData(userData)
                .withIamInstanceProfile(new IamInstanceProfileSpecification().withName("ec2-dynamo-instance-profile"))
                .withTagSpecifications(new TagSpecification()
                        .withResourceType("instance")
                        .withTags(
                                new Tag().withKey("autoscaler").withValue("cnv"),
                                new Tag().withKey("CreatedBy").withValue("AutoScaler")));

        List<Instance> launched = ec2.runInstances(request).getReservation().getInstances();

        for (Instance instance : launched) {
            InstanceRecords.addRecord(instance.getPrivateIpAddress(), instance.getInstanceId());
            System.out.println("Launched instance: " + instance.getInstanceId());
        }
    }

    public void terminateInstances(List<String> instances_id) {
        for (String id : instances_id) {
            InstanceRecord record = InstanceRecords.getInstanceByID(id);
            if (record == null) {
                ec2.terminateInstances(new TerminateInstancesRequest().withInstanceIds(id));
                continue;
            }
            if (record.getisTerminating()) {
                System.out.println(String.format("Instance %s already terminating...", record.getID()));
                continue;
            }
            new Thread(() -> {
                System.out.println("Waiting to all requests from " + id + " to finish...");
                record.waitForRequestsToTerminate();
                InstanceRecords.removeByID(id);
                ec2.terminateInstances(new TerminateInstancesRequest().withInstanceIds(instances_id));
            }).start();
        }
    }

    private String getSecurityGroupId() {
        return ec2.describeSecurityGroups(new DescribeSecurityGroupsRequest()
                        .withFilters(new Filter("tag:Name").withValues("terraform-gaming-instance")))
                .getSecurityGroups().get(0).getGroupId();
    }

    private String getSubnetId() {
        return ec2.describeSubnets(new DescribeSubnetsRequest()
                        .withFilters(new Filter("tag:Name").withValues("main-subnet")))
                .getSubnets().get(0).getSubnetId();
    }
}