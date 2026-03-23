package com.trading.api;

import com.trading.api.dto.OrderResponse;
import com.trading.api.dto.PlaceOrderRequest;
import com.trading.domain.OrderResult;
import com.trading.domain.PlaceOrderCommand;
import com.trading.port.OrderService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/orders")
    public OrderResponse placeOrder(@RequestBody PlaceOrderRequest request) {
        List<PlaceOrderCommand.Item> items = request.assets().stream()
                .map(a -> new PlaceOrderCommand.Item(a.symbol(), a.quantity()))
                .toList();

        OrderResult result = orderService.placeOrder(new PlaceOrderCommand(request.userId(), items));
        return new OrderResponse(result.orderId(), result.status().name(), result.itemsReceived());
    }
}
