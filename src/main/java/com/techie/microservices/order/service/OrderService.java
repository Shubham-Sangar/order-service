package com.techie.microservices.order.service;

import com.techie.microservices.order.client.InventoryClient;
import com.techie.microservices.order.dto.OrderRequest;
import com.techie.microservices.order.dto.OrderResponse;
import com.techie.microservices.order.event.OrderPlacedEvent;
import com.techie.microservices.order.kafka.OrderProducer;
import com.techie.microservices.order.model.Order;
import com.techie.microservices.order.repository.OrderRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final InventoryClient inventoryClient;
    private final OrderProducer orderProducer;

    @CircuitBreaker(name = "inventory", fallbackMethod = "inventoryFallback")
    public OrderResponse placeOrder(OrderRequest request) {

        log.info("Checking inventory for skuCode: {} with quantity: {}",
                request.skuCode(), request.quantity());

        boolean inStock = inventoryClient.isInStock(
                request.skuCode(),
                request.quantity()
        );

        if (!inStock) {
            throw new RuntimeException("Product is not in stock");
        }

        Order order = Order.builder()
                .orderNumber(UUID.randomUUID().toString())
                .skuCode(request.skuCode())
                .price(request.price())
                .quantity(request.quantity())
                .build();

        Order savedOrder = orderRepository.save(order);

        // 🔥 Publish Kafka Event
        orderProducer.sendOrderPlacedEvent(
                new OrderPlacedEvent(
                        savedOrder.getId(),
                        savedOrder.getOrderNumber(),
                        savedOrder.getSkuCode(),
                        savedOrder.getPrice(),
                        savedOrder.getQuantity()
                )
        );

        log.info("Order placed successfully with order number: {}", savedOrder.getOrderNumber());

        return new OrderResponse(
                savedOrder.getId(),
                savedOrder.getOrderNumber(),
                savedOrder.getSkuCode(),
                savedOrder.getPrice(),
                savedOrder.getQuantity()
        );
    }

    // 🔁 FALLBACK METHOD - must have same parameters + Throwable
    public OrderResponse inventoryFallback(OrderRequest request, Throwable ex) {
        log.error("Circuit breaker activated - Inventory service unavailable. Error: {}",
                ex.getMessage());
        throw new RuntimeException(
                "Inventory service is unavailable. Please try again later. Error: " + ex.getMessage()
        );
    }
}
