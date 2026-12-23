package com.shopsphere.order.controller;

import com.shopsphere.order.dto.request.CreateOrderRequest;
import com.shopsphere.order.dto.response.OrderResponse;
import com.shopsphere.order.service.JwtService;
import com.shopsphere.order.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
            @RequestBody CreateOrderRequest request) {

        String token = authorization.substring(7);

        UUID customerId = jwtService.extractUserId(token);

        return ResponseEntity.ok(
                orderService.createOrder(customerId, request)
        );
    }
}
