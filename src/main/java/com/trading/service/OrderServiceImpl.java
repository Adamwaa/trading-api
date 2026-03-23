package com.trading.service;

import com.trading.domain.AssetNotFoundException;
import com.trading.domain.OrderItem;
import com.trading.domain.OrderResult;
import com.trading.domain.OrderStatus;
import com.trading.domain.PlaceOrderCommand;
import com.trading.domain.ValidationException;
import com.trading.port.AssetPort;
import com.trading.port.OrderRepository;
import com.trading.port.OrderService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class OrderServiceImpl implements OrderService {

    private final AssetPort assetPort;
    private final OrderRepository orderRepository;

    public OrderServiceImpl(AssetPort assetPort, OrderRepository orderRepository) {
        this.assetPort = assetPort;
        this.orderRepository = orderRepository;
    }

    @Override
    public OrderResult placeOrder(PlaceOrderCommand command) {
        validateStructure(command);

        String orderId = UUID.randomUUID().toString();
        List<OrderItem> items = resolveItems(orderId, command);

        orderRepository.saveOrder(orderId, command.userId(), OrderStatus.ACCEPTED, items);
        return new OrderResult(orderId, OrderStatus.ACCEPTED, items.size());
    }

    private void validateStructure(PlaceOrderCommand command) {
        if (command.userId() == null || command.userId().isBlank()) {
            throw new ValidationException("userId must not be null or blank");
        }
        if (command.items() == null || command.items().isEmpty()) {
            throw new ValidationException("Order must contain at least 1 item");
        }
        if (command.items().size() > 300) {
            throw new ValidationException("Order must not exceed 300 items");
        }
        for (PlaceOrderCommand.Item item : command.items()) {
            if (item.quantity() <= 0) {
                throw new ValidationException("Quantity must be greater than 0 for symbol: " + item.symbol());
            }
        }
        Set<String> seen = new HashSet<>();
        List<String> duplicates = new ArrayList<>();
        for (PlaceOrderCommand.Item item : command.items()) {
            if (!seen.add(item.symbol())) {
                duplicates.add(item.symbol());
            }
        }
        if (!duplicates.isEmpty()) {
            throw new ValidationException("Duplicate symbols: " + duplicates);
        }
    }

    private List<OrderItem> resolveItems(String orderId, PlaceOrderCommand command) {
        List<OrderItem> items = new ArrayList<>();
        List<String> notFound = new ArrayList<>();

        for (PlaceOrderCommand.Item item : command.items()) {
            var asset = assetPort.getAsset(item.symbol());
            if (asset.isEmpty()) {
                notFound.add(item.symbol());
            } else {
                items.add(new OrderItem(
                        orderId,
                        command.userId(),
                        item.symbol(),
                        item.quantity(),
                        asset.get().price(),
                        OrderStatus.ACCEPTED
                ));
            }
        }

        if (!notFound.isEmpty()) {
            throw new AssetNotFoundException(notFound);
        }
        return items;
    }
}
