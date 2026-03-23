package com.trading.service;

import com.trading.domain.Asset;
import com.trading.domain.AssetNotFoundException;
import com.trading.domain.OrderItem;
import com.trading.domain.OrderResult;
import com.trading.domain.OrderStatus;
import com.trading.domain.PlaceOrderCommand;
import com.trading.domain.ValidationException;
import com.trading.port.AssetPort;
import com.trading.port.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderServiceImplTest {

    private AssetPort assetPort;
    private OrderRepository orderRepository;
    private OrderServiceImpl service;

    @BeforeEach
    void setUp() {
        assetPort = Mockito.mock(AssetPort.class);
        orderRepository = Mockito.mock(OrderRepository.class);
        service = new OrderServiceImpl(assetPort, orderRepository);
    }

    @Test
    void placeOrder_validOrder_returnsAccepted() {
        when(assetPort.getAsset("AAPL")).thenReturn(Optional.of(new Asset("AAPL", "Apple", 189.50)));
        when(assetPort.getAsset("MSFT")).thenReturn(Optional.of(new Asset("MSFT", "Microsoft", 402.33)));

        var command = new PlaceOrderCommand("user1", List.of(
                new PlaceOrderCommand.Item("AAPL", 10),
                new PlaceOrderCommand.Item("MSFT", 5)));

        OrderResult result = service.placeOrder(command);

        assertNotNull(result.orderId());
        assertEquals(OrderStatus.ACCEPTED, result.status());
        assertEquals(2, result.itemsReceived());
    }

    @Test
    void rejectsEmptyItemsList() {
        var command = new PlaceOrderCommand("user1", Collections.emptyList());
        assertThrows(ValidationException.class, () -> service.placeOrder(command));
    }

    @Test
    void rejectsOrderExceeding300Assets() {
        List<PlaceOrderCommand.Item> items = java.util.stream.IntStream.rangeClosed(1, 301)
                .mapToObj(i -> new PlaceOrderCommand.Item("SYM" + i, 1))
                .toList();
        var command = new PlaceOrderCommand("user1", items);
        assertThrows(ValidationException.class, () -> service.placeOrder(command));
    }

    @Test
    void rejectsZeroQuantity() {
        var command = new PlaceOrderCommand("user1", List.of(
                new PlaceOrderCommand.Item("AAPL", 0)));
        assertThrows(ValidationException.class, () -> service.placeOrder(command));
    }

    @Test
    void rejectsNegativeQuantity() {
        var command = new PlaceOrderCommand("user1", List.of(
                new PlaceOrderCommand.Item("AAPL", -1)));
        assertThrows(ValidationException.class, () -> service.placeOrder(command));
    }

    @Test
    void rejectsOrderWithDuplicateSymbols() {
        var command = new PlaceOrderCommand("user1", List.of(
                new PlaceOrderCommand.Item("AAPL", 5),
                new PlaceOrderCommand.Item("AAPL", 10)));

        var ex = assertThrows(ValidationException.class, () -> service.placeOrder(command));
        assertTrue(ex.getMessage().contains("AAPL"));
    }

    @Test
    void throwsWhenAssetNotFound() {
        when(assetPort.getAsset("FAKE")).thenReturn(Optional.empty());

        var command = new PlaceOrderCommand("user1", List.of(
                new PlaceOrderCommand.Item("FAKE", 1)));

        var ex = assertThrows(AssetNotFoundException.class, () -> service.placeOrder(command));
        assertTrue(ex.getSymbols().contains("FAKE"));
    }

    @Test
    void doesNotPersistAnythingWhenOneAssetInvalid() {
        when(assetPort.getAsset("AAPL")).thenReturn(Optional.of(new Asset("AAPL", "Apple", 189.50)));
        when(assetPort.getAsset("FAKE")).thenReturn(Optional.empty());

        var command = new PlaceOrderCommand("user1", List.of(
                new PlaceOrderCommand.Item("AAPL", 5),
                new PlaceOrderCommand.Item("FAKE", 3)));

        assertThrows(AssetNotFoundException.class, () -> service.placeOrder(command));
        verify(orderRepository, never()).saveOrder(anyString(), anyString(), any(), anyList());
    }

    @SuppressWarnings("unchecked")
    @Test
    void snapshotsPriceAtOrderTime() {
        when(assetPort.getAsset("AAPL")).thenReturn(Optional.of(new Asset("AAPL", "Apple", 189.50)));

        var command = new PlaceOrderCommand("user1", List.of(
                new PlaceOrderCommand.Item("AAPL", 10)));

        service.placeOrder(command);

        ArgumentCaptor<List<OrderItem>> captor = ArgumentCaptor.forClass(List.class);
        verify(orderRepository).saveOrder(anyString(), anyString(), any(), captor.capture());

        List<OrderItem> items = captor.getValue();
        assertEquals(1, items.size());
        assertEquals(189.50, items.get(0).priceSnapshot());
    }

    @Test
    void rejectsNullUserId() {
        var command = new PlaceOrderCommand(null, List.of(
                new PlaceOrderCommand.Item("AAPL", 1)));
        assertThrows(ValidationException.class, () -> service.placeOrder(command));
    }

    @Test
    void rejectsBlankUserId() {
        var command = new PlaceOrderCommand("   ", List.of(
                new PlaceOrderCommand.Item("AAPL", 1)));
        assertThrows(ValidationException.class, () -> service.placeOrder(command));
    }
}
