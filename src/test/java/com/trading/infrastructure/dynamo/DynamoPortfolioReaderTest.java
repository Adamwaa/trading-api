package com.trading.infrastructure.dynamo;

import com.trading.domain.Portfolio;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DynamoPortfolioReaderTest {

    private final DynamoPortfolioReader reader = new DynamoPortfolioReader(null, "unused");

    @Test
    void singleSymbolSingleOrder() {
        var items = List.of(item("AAPL", 10, 189.50));

        List<Portfolio> result = reader.aggregate(items);

        assertEquals(1, result.size());
        assertEquals("AAPL", result.get(0).symbol());
        assertEquals(10, result.get(0).totalQuantity());
        assertEquals(189.50, result.get(0).averagePrice(), 0.01);
    }

    @Test
    void singleSymbolMultipleOrders() {
        var items = List.of(
                item("AAPL", 5, 180.0),
                item("AAPL", 10, 190.0));

        List<Portfolio> result = reader.aggregate(items);

        assertEquals(1, result.size());
        assertEquals(15, result.get(0).totalQuantity());
        assertEquals(186.67, result.get(0).averagePrice(), 0.01);
    }

    @Test
    void multipleSymbols() {
        var items = List.of(
                item("AAPL", 5, 180.0),
                item("MSFT", 3, 400.0));

        List<Portfolio> result = reader.aggregate(items);

        assertEquals(2, result.size());
        assertTrue(result.stream().anyMatch(p -> p.symbol().equals("AAPL")));
        assertTrue(result.stream().anyMatch(p -> p.symbol().equals("MSFT")));
    }

    @Test
    void emptyPortfolio() {
        List<Portfolio> result = reader.aggregate(Collections.emptyList());
        assertTrue(result.isEmpty());
    }

    private Map<String, AttributeValue> item(String symbol, int quantity, double price) {
        return Map.of(
                "symbol", AttributeValue.fromS(symbol),
                "quantity", AttributeValue.fromN(String.valueOf(quantity)),
                "priceSnapshot", AttributeValue.fromN(String.valueOf(price)));
    }
}
