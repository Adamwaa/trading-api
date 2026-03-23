package com.trading.domain;

public record OrderResult(String orderId, OrderStatus status, int itemsReceived) {}
