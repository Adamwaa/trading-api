package com.trading.port;

import com.trading.domain.OrderResult;
import com.trading.domain.PlaceOrderCommand;

public interface OrderService {
    OrderResult placeOrder(PlaceOrderCommand command);
}
