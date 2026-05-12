package pt.ulisboa.tecnico.cnv.complexity;

import java.util.ArrayList;
import java.util.List;

import software.amazon.awssdk.enhanced.dynamodb.*;
import software.amazon.awssdk.enhanced.dynamodb.model.CreateTableEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.ScanEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DescribeTableRequest;
import software.amazon.awssdk.services.dynamodb.model.ListTablesResponse;
import software.amazon.awssdk.services.dynamodb.model.ProvisionedThroughput;

public class ComplexityStorage {


    private static final DynamoDbClient dynamoClient = DynamoDbClient.builder().region(Region.of("us-east-1")).build();
    private static final DynamoDbEnhancedClient enhancedClient = DynamoDbEnhancedClient.builder().dynamoDbClient(dynamoClient).build();
    private static final DynamoDbTable<ComplexityRecord> complexityTable = enhancedClient.table("COMPLEXITY", TableSchema.fromBean(ComplexityRecord.class));

    public ComplexityStorage() {}

    public static void createTable() {
        ListTablesResponse listTables = dynamoClient.listTables();
        if (!listTables.tableNames().contains("COMPLEXITY")) {

            try {
                complexityTable.createTable(CreateTableEnhancedRequest.builder()
                        .provisionedThroughput(ProvisionedThroughput.builder()
                                .readCapacityUnits(5L)
                                .writeCapacityUnits(5L)
                                .build())
                        .build());

                dynamoClient.waiter().waitUntilTableExists(
                        DescribeTableRequest.builder().tableName("COMPLEXITY").build()
                );

            } catch (Exception e) {
                e.printStackTrace();
            }
        } 
    }

    public static void storeFractalsComplexity(long complexity, int width, int height, int maxIterations) {
        ComplexityRecord cr = new ComplexityRecord();
        cr.setRequestType("FRACTALS");
        cr.setFractalsParams(width, height, maxIterations);
        cr.setComplexity(complexity);
        complexityTable.putItem(cr);
    }

    public static void storeGrayscottComplexity(long complexity, int size, int maxIterations, double F, double K, String seedMode, boolean stopOnExtinction) {
        ComplexityRecord cr = new ComplexityRecord();
        cr.setRequestType("GRAYSCOTT");
        cr.setGrayscottParams(size, maxIterations, F, K, seedMode, stopOnExtinction);
        cr.setComplexity(complexity);
        complexityTable.putItem(cr);
    }

    public static void storeDnaComplexity(long complexity, int minLength, int seq1Length, int seq2Length, boolean stopOnFirst) {
        ComplexityRecord cr = new ComplexityRecord();
        cr.setRequestType("DNA");
        cr.setDnaParams(minLength, seq1Length, seq2Length, stopOnFirst);
        cr.setComplexity(complexity);
        complexityTable.putItem(cr);
    }

    public static List<ComplexityRecord> getFractalsRecords() {
        return getRecordsByRequestType("FRACTALS");
    }

    public static List<ComplexityRecord> getGrayscottRecords() {
        return getRecordsByRequestType("GRAYSCOTT");
    }

    public static List<ComplexityRecord> getDnaRecords() {
        return getRecordsByRequestType("DNA");
    }

    private static List<ComplexityRecord> getRecordsByRequestType(String requestType) {
        List<ComplexityRecord> records = new ArrayList<>();
        
        try {

            var request = ScanEnhancedRequest.builder()
                    .filterExpression(Expression.builder()
                            .expression("requestType = :requestType")
                            .putExpressionValue(":requestType", AttributeValue.builder().s(requestType).build())
                            .build())
                    .build();
            
            var results = complexityTable.scan(request);
            results.items().forEach(records::add);
            
            // If you have a lot of records, you might need to handle pagination:
            // while (results.lastEvaluatedKey() != null) {
            //     request = request.toBuilder().exclusiveStartKey(results.lastEvaluatedKey()).build();
            //     results = complexityTable.scan(request);
            //     results.items().forEach(records::add);
            // }
            
        } catch (Exception e) {
            e.printStackTrace();
        }
        return records;
    }
}