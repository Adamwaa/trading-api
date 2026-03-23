package com.trading.port;

import com.trading.domain.OrderItem;
import com.trading.domain.OrderStatus;

import java.util.List;

public interface OrderRepository {
    void saveOrder(String orderId, String userId, OrderStatus status, List<OrderItem> items);
}
