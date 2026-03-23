package com.trading.domain;

import java.util.List;

public record PlaceOrderCommand(
    String userId,
    List<PlaceOrderCommand.Item> items
) {
    public record Item(String symbol, int quantity) {}
}
