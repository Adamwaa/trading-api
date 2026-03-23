package com.trading.infrastructure.dynamo;

import com.trading.domain.Portfolio;
import com.trading.port.PortfolioPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class DynamoPortfolioReader implements PortfolioPort {

    private final DynamoDbClient client;
    private final String tableName;

    public DynamoPortfolioReader(DynamoDbClient client,
                                 @Value("${aws.dynamodb.table-name}") String tableName) {
        this.client = client;
        this.tableName = tableName;
    }

    @Override
    public List<Portfolio> getUserPortfolio(String userId) {
        var response = client.query(QueryRequest.builder()
                .tableName(tableName)
                .indexName("gsi1pk-gsi1sk-index")
                .keyConditionExpression("gsi1pk = :pk")
                .expressionAttributeValues(Map.of(":pk", AttributeValue.fromS("PORTFOLIO#" + userId)))
                .build());

        return aggregate(response.items());
    }

    List<Portfolio> aggregate(List<Map<String, AttributeValue>> items) {
        return items.stream()
                .collect(Collectors.groupingBy(item -> item.get("symbol").s()))
                .entrySet().stream()
                .map(entry -> {
                    int totalQty = entry.getValue().stream()
                            .mapToInt(i -> Integer.parseInt(i.get("quantity").n()))
                            .sum();
                    double weightedSum = entry.getValue().stream()
                            .mapToDouble(i -> Double.parseDouble(i.get("priceSnapshot").n())
                                         * Integer.parseInt(i.get("quantity").n()))
                            .sum();
                    return new Portfolio(entry.getKey(), totalQty, weightedSum / totalQty);
                })
                .toList();
    }
}
