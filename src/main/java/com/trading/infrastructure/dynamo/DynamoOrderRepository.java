package com.trading.infrastructure.dynamo;

import com.trading.domain.OrderItem;
import com.trading.domain.OrderStatus;
import com.trading.port.OrderRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.PutRequest;
import software.amazon.awssdk.services.dynamodb.model.WriteRequest;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class DynamoOrderRepository implements OrderRepository {

    private final DynamoDbClient client;
    private final String tableName;

    public DynamoOrderRepository(DynamoDbClient client,
                                 @Value("${aws.dynamodb.table-name}") String tableName) {
        this.client = client;
        this.tableName = tableName;
    }

    @Override
    public void saveOrder(String orderId, String userId, OrderStatus status, List<OrderItem> items) {
        List<WriteRequest> requests = new ArrayList<>();

        Map<String, AttributeValue> header = new HashMap<>();
        header.put("pk", AttributeValue.fromS("USER#" + userId));
        header.put("sk", AttributeValue.fromS("ORDER#" + orderId));
        header.put("status", AttributeValue.fromS(status.name()));
        header.put("itemCount", AttributeValue.fromN(String.valueOf(items.size())));
        header.put("createdAt", AttributeValue.fromS(Instant.now().toString()));
        requests.add(WriteRequest.builder().putRequest(PutRequest.builder().item(header).build()).build());

        for (OrderItem item : items) {
            Map<String, AttributeValue> row = new HashMap<>();
            row.put("pk", AttributeValue.fromS("USER#" + userId));
            row.put("sk", AttributeValue.fromS("ORDER#" + orderId + "#ITEM#" + item.symbol()));
            row.put("quantity", AttributeValue.fromN(String.valueOf(item.quantity())));
            row.put("priceSnapshot", AttributeValue.fromN(String.valueOf(item.priceSnapshot())));
            row.put("status", AttributeValue.fromS(status.name()));
            row.put("orderId", AttributeValue.fromS(orderId));
            row.put("symbol", AttributeValue.fromS(item.symbol()));
            requests.add(WriteRequest.builder().putRequest(PutRequest.builder().item(row).build()).build());
        }

        for (int i = 0; i < requests.size(); i += 25) {
            var batch = requests.subList(i, Math.min(i + 25, requests.size()));
            client.batchWriteItem(b -> b.requestItems(Map.of(tableName, batch)));
        }
    }
}
