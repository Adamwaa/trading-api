package com.trading.infrastructure.dynamo;

import com.trading.domain.Asset;
import com.trading.port.AssetPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class DynamoAssetRepository implements AssetPort {

    private final DynamoDbClient client;
    private final String tableName;

    public DynamoAssetRepository(DynamoDbClient client,
                                 @Value("${aws.dynamodb.table-name}") String tableName) {
        this.client = client;
        this.tableName = tableName;
    }

    @Override
    public List<Asset> getAvailableAssets() {
        var response = client.query(QueryRequest.builder()
                .tableName(tableName)
                .keyConditionExpression("pk = :pk")
                .expressionAttributeValues(Map.of(":pk", AttributeValue.fromS("ASSET")))
                .build());

        return response.items().stream()
                .map(this::toAsset)
                .toList();
    }

    @Override
    public Optional<Asset> getAsset(String symbol) {
        var response = client.getItem(GetItemRequest.builder()
                .tableName(tableName)
                .key(Map.of(
                        "pk", AttributeValue.fromS("ASSET"),
                        "sk", AttributeValue.fromS(symbol)))
                .build());

        if (!response.hasItem() || response.item().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(toAsset(response.item()));
    }

    private Asset toAsset(Map<String, AttributeValue> item) {
        return new Asset(
                item.get("sk").s(),
                item.get("name").s(),
                Double.parseDouble(item.get("price").n()));
    }
}
