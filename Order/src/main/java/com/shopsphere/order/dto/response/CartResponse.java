package com.shopsphere.order.dto.response;

import com.shopsphere.order.enums.CartStatus;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
public class CartResponse {
    private UUID id;

    private UUID customerId;

    private CartStatus status;

    private List<CartItemResponse> cartItems;
}
