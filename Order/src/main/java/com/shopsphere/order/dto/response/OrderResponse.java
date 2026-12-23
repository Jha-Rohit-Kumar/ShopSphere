package com.shopsphere.order.dto.response;

import com.shopsphere.order.entity.OrderItem;
import com.shopsphere.order.enums.OrderStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;


@Data
public class OrderResponse {
    private UUID id;
    private OrderStatus status;
    private UUID customerId;
    private UUID cartId;
    private List<OrderItem> items;
    private BigDecimal totalAmount;
    private Instant createdAt;
}
