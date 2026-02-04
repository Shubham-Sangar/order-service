package com.techie.microservices.order.kafka;

import com.techie.microservices.order.event.OrderPlacedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OrderProducer {

    private final KafkaTemplate<String, OrderPlacedEvent> kafkaTemplate;

    private static final String TOPIC = "order-events";

    public void sendOrderPlacedEvent(OrderPlacedEvent event) {
        kafkaTemplate.send(TOPIC, event.orderNumber(), event);
    }
}
