package com.shopsphere.order.client;

import com.shopsphere.order.dto.response.CartResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

import java.util.UUID;

@FeignClient(
        name = "cart-service",
        url = "${services.cart.url}"
)
public interface CartClient {

    @GetMapping("/api/v1/cart/{cartId}")
    CartResponse getCartById(
            @PathVariable("cartId") UUID cartId
    );

    @PutMapping("/api/v1/cart/{customerId}/{cartId}/checkout")
    void checkoutCart(
            @PathVariable("customerId") UUID customerId,
            @PathVariable("cartId") UUID cartId
    );
}
