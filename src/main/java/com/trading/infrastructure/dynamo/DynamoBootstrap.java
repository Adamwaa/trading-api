package com.trading.infrastructure.dynamo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.BillingMode;
import software.amazon.awssdk.services.dynamodb.model.CreateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.GlobalSecondaryIndex;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.Projection;
import software.amazon.awssdk.services.dynamodb.model.ProjectionType;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;

import java.util.List;
import java.util.Map;

@Component
public class DynamoBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DynamoBootstrap.class);

    private final DynamoDbClient client;
    private final String tableName;

    public DynamoBootstrap(DynamoDbClient client,
                           @Value("${aws.dynamodb.table-name}") String tableName) {
        this.client = client;
        this.tableName = tableName;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (tableExists()) {
            log.info("Table {} already exists", tableName);
            return;
        }
        createTable();
        seedAssets();
    }

    private boolean tableExists() {
        try {
            client.describeTable(b -> b.tableName(tableName));
            return true;
        } catch (ResourceNotFoundException e) {
            return false;
        }
    }

    private void createTable() {
        client.createTable(CreateTableRequest.builder()
                .tableName(tableName)
                .keySchema(
                        KeySchemaElement.builder().attributeName("pk").keyType(KeyType.HASH).build(),
                        KeySchemaElement.builder().attributeName("sk").keyType(KeyType.RANGE).build())
                .attributeDefinitions(
                        AttributeDefinition.builder().attributeName("pk").attributeType(ScalarAttributeType.S).build(),
                        AttributeDefinition.builder().attributeName("sk").attributeType(ScalarAttributeType.S).build(),
                        AttributeDefinition.builder().attributeName("gsi1pk").attributeType(ScalarAttributeType.S).build(),
                        AttributeDefinition.builder().attributeName("gsi1sk").attributeType(ScalarAttributeType.S).build())
                .globalSecondaryIndexes(GlobalSecondaryIndex.builder()
                        .indexName("gsi1pk-gsi1sk-index")
                        .keySchema(
                                KeySchemaElement.builder().attributeName("gsi1pk").keyType(KeyType.HASH).build(),
                                KeySchemaElement.builder().attributeName("gsi1sk").keyType(KeyType.RANGE).build())
                        .projection(Projection.builder().projectionType(ProjectionType.ALL).build())
                        .build())
                .billingMode(BillingMode.PAY_PER_REQUEST)
                .build());

        client.waiter().waitUntilTableExists(b -> b.tableName(tableName));
        log.info("Created table {}", tableName);
    }

    private void seedAssets() {
        var assets = List.of(
                asset("AAPL", "Apple Inc.", 189.50),
                asset("MSFT", "Microsoft", 402.33),
                asset("TSLA", "Tesla", 215.40),
                asset("GOOGL", "Alphabet", 175.80),
                asset("AMZN", "Amazon", 185.60),
                asset("META", "Meta Platforms", 505.75),
                asset("NVDA", "Nvidia", 875.30),
                asset("JPM", "JPMorgan Chase", 198.45),
                asset("V", "Visa", 280.12),
                asset("NFLX", "Netflix", 625.80));

        for (var item : assets) {
            client.putItem(PutItemRequest.builder()
                    .tableName(tableName)
                    .item(item)
                    .build());
        }
        log.info("Seeded {} assets", assets.size());
    }

    private Map<String, AttributeValue> asset(String symbol, String name, double price) {
        return Map.of(
                "pk", AttributeValue.fromS("ASSET"),
                "sk", AttributeValue.fromS(symbol),
                "name", AttributeValue.fromS(name),
                "price", AttributeValue.fromN(String.valueOf(price)));
    }
}
