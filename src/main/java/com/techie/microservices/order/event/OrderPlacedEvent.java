package com.techie.microservices.order.event;

import java.math.BigDecimal;

public record OrderPlacedEvent(
        Long orderId,
        String orderNumber,
        String skuCode,
        BigDecimal price,
        Integer quantity
) {
}
