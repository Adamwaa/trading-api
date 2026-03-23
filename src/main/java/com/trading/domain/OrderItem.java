package com.trading.domain;

public record OrderItem(
    String orderId,
    String userId,
    String symbol,
    int quantity,
    double priceSnapshot,
    OrderStatus status
) {}
