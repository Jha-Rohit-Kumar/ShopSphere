package com.shopsphere.order.dto.request;

import lombok.Data;

import java.util.UUID;


@Data
public class CreateOrderRequest {
    private UUID cartId;
}
