package com.shopsphere.order.service;

import com.shopsphere.order.dto.request.CreateOrderRequest;
import com.shopsphere.order.dto.response.OrderResponse;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.enums.OrderStatus;
import com.shopsphere.order.exception.InvalidOrderException;
import com.shopsphere.order.exception.OrderNotFoundException;
import com.shopsphere.order.repository.OrderRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderCreationService orderCreationService;

    public OrderService(OrderRepository orderRepository, OrderCreationService orderCreationService) {
        this.orderRepository = orderRepository;
        this.orderCreationService = orderCreationService;
    }

    public OrderResponse createOrder(
            UUID customerId,
            CreateOrderRequest request,
            UUID idempotencyKey) {

        if (idempotencyKey == null) {
            throw new InvalidOrderException(
                    "Idempotency key is required"
            );
        }

        // 1. Check existing order
        Optional<Order> existing = orderRepository.findByIdempotencyKey(idempotencyKey);

        if (existing.isPresent()) {
            return validateExistingOrder(
                    existing.get(), customerId, request
            );
        }

        try {
            // 2. Create order in a separate transaction
            Order savedOrder = orderCreationService.createNewOrder(customerId, request, idempotencyKey);

            return mapToOrderResponse(savedOrder);

        } catch (DataIntegrityViolationException exception) {

            // 3. The creation transaction has rolled back.
            // Check whether another request created this order.
            return orderRepository.findByIdempotencyKey(idempotencyKey)
                    .map(order -> validateExistingOrder(order, customerId, request))
                    .orElseThrow(() -> exception);
        }
    }

    private OrderResponse validateExistingOrder(Order order, UUID customerId, CreateOrderRequest request) {

        if (!order.getCustomerId().equals(customerId)) {
            throw new InvalidOrderException(
                    "Idempotency key already belongs to another customer"
            );
        }

        if (!order.getCartId().equals(request.getCartId())) {
            throw new InvalidOrderException(
                    "Idempotency key cannot be reused for a different cart"
            );
        }

        return mapToOrderResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(UUID orderId, UUID customerId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new OrderNotFoundException("Order does not exist")
                );

        if (!order.getCustomerId().equals(customerId)) {
            throw new InvalidOrderException(
                    "You are not authorized to access this order"
            );
        }

        return mapToOrderResponse(order);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrderByCustomerId(UUID customerId) {
        List<Order> orderList = orderRepository.findByCustomerId(customerId);

        List<OrderResponse> orderResponseList = new ArrayList<>();

        for (Order order : orderList) {
            orderResponseList.add(mapToOrderResponse(order));
        }

        return orderResponseList;
    }

    @Transactional
    public void cancelOrder(UUID orderId, UUID customerId) {
        Order order = orderRepository.findById(orderId).orElseThrow(() -> new OrderNotFoundException("Order does not exist!"));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidOrderException("Order already cancelled");
        }

        if (order.getStatus() == OrderStatus.PAYMENT_FAILED) {
            throw new InvalidOrderException("Failed payment order cannot be cancelled");
        }

        if (!order.getCustomerId().equals(customerId)) {
            throw new InvalidOrderException(
                    "You are not authorized to access this order"
            );
        }

        order.setStatus(OrderStatus.CANCELLED);

        orderRepository.save(order);
    }


    private OrderResponse mapToOrderResponse(Order order) {

        OrderResponse response = new OrderResponse();

        response.setId(order.getId());
        response.setCartId(order.getCartId());
        response.setCustomerId(order.getCustomerId());
        response.setItems(order.getOrderItems());
        response.setStatus(order.getStatus());
        response.setTotalAmount(order.getTotalAmount());

        return response;
    }


}
