package com.trading.infrastructure.dynamo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class PriceFeed {

    private static final Logger log = LoggerFactory.getLogger(PriceFeed.class);

    private final DynamoDbClient client;
    private final String tableName;

    public PriceFeed(DynamoDbClient client,
                     @Value("${aws.dynamodb.table-name}") String tableName) {
        this.client = client;
        this.tableName = tableName;
    }

    @Scheduled(fixedRate = 30000)
    public void updatePrices() {
        try {
            var response = client.query(QueryRequest.builder()
                    .tableName(tableName)
                    .keyConditionExpression("pk = :pk")
                    .expressionAttributeValues(Map.of(":pk", AttributeValue.fromS("ASSET")))
                    .build());

            for (var item : response.items()) {
                double currentPrice = Double.parseDouble(item.get("price").n());
                double change = 1 + ThreadLocalRandom.current().nextDouble(-0.02, 0.02);
                double newPrice = currentPrice * change;

                client.updateItem(UpdateItemRequest.builder()
                        .tableName(tableName)
                        .key(Map.of(
                                "pk", AttributeValue.fromS("ASSET"),
                                "sk", item.get("sk")))
                        .updateExpression("SET price = :p, updatedAt = :u")
                        .expressionAttributeValues(Map.of(
                                ":p", AttributeValue.fromN(String.valueOf(newPrice)),
                                ":u", AttributeValue.fromS(Instant.now().toString())))
                        .build());
            }
        } catch (Exception e) {
            log.error("Failed to update prices", e);
        }
    }
}
