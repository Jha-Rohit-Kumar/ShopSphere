package com.shopsphere.order.controller;

import com.shopsphere.order.dto.request.CreateOrderRequest;
import com.shopsphere.order.dto.response.OrderResponse;
import com.shopsphere.order.service.JwtService;
import com.shopsphere.order.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/order")
public class OrderController {

    private final OrderService orderService;
    private final JwtService jwtService;

    public OrderController(OrderService orderService, JwtService jwtService) {
        this.orderService = orderService;
        this.jwtService = jwtService;
    }


    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(
            @RequestHeader("Authorization") String authorization,
            @RequestHeader("Idempotency-Key") UUID idempotencyKey,
            @RequestBody CreateOrderRequest request) {

        String token = authorization.substring(7);

        UUID customerId = jwtService.extractUserId(token);

        return ResponseEntity.ok(
                orderService.createOrder(customerId, request, idempotencyKey)
        );
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderResponse> getOrderById(
            @PathVariable UUID orderId,
            @RequestHeader("Authorization") String authorization) {

        UUID customerId = jwtService.extractUserId(
                authorization.substring(7)
        );

        return ResponseEntity.ok(
                orderService.getOrderById(orderId, customerId)
        );
    }

    @GetMapping("/customer")
    public ResponseEntity<List<OrderResponse>> getOrderByCustomerId(
            @RequestHeader("Authorization") String authorization) {

        UUID customerId = jwtService.extractUserId(
                authorization.substring(7)
        );

        return ResponseEntity.ok(
                orderService.getOrderByCustomerId(customerId)
        );
    }

    @PatchMapping("/{orderId}/cancel")
    public ResponseEntity<Void> cancelOrder(
            @PathVariable UUID orderId,
            @RequestHeader("Authorization") String authorization) {

        UUID customerId = jwtService.extractUserId(
                authorization.substring(7)
        );

        orderService.cancelOrder(orderId, customerId);

        return ResponseEntity.noContent().build();
    }
}
