package com.trading.api.dto;

import java.util.List;

public record PlaceOrderRequest(
    String userId,
    List<PlaceOrderRequest.AssetOrder> assets
) {
    public record AssetOrder(String symbol, int quantity) {}
}
