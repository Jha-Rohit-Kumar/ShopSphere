package com.shopsphere.order.service;

import com.shopsphere.order.client.CartClient;
import com.shopsphere.order.dto.request.CreateOrderRequest;
import com.shopsphere.order.dto.response.CartItemResponse;
import com.shopsphere.order.dto.response.CartResponse;
import com.shopsphere.order.dto.response.OrderResponse;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.entity.OrderItem;
import com.shopsphere.order.enums.CartStatus;
import com.shopsphere.order.enums.OrderStatus;
import com.shopsphere.order.exception.CartOwnershipException;
import com.shopsphere.order.exception.InvalidCartException;
import com.shopsphere.order.exception.InvalidOrderException;
import com.shopsphere.order.exception.OrderNotFoundException;
import com.shopsphere.order.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    private final CartClient cartClient;
    private final OrderRepository orderRepository;

    public OrderService(CartClient cartClient, OrderRepository orderRepository) {
        this.cartClient = cartClient;
        this.orderRepository = orderRepository;
    }

    @Transactional
    public OrderResponse createOrder(
            UUID customerId,
            CreateOrderRequest request) {

        // 1. Fetch cart
        CartResponse cartResponse = cartClient.getCartById(request.getCartId());

        // 2. Validate cart ownership
        if (!customerId.equals(cartResponse.getCustomerId())) {
            throw new CartOwnershipException("Cart does not belong to customer");
        }

        // 3. Validate cart status
        if (cartResponse.getStatus() != CartStatus.ACTIVE) {
            throw new InvalidCartException("Cart is not active");
        }

        // 4. Validate cart items
        if (cartResponse.getCartItems() == null ||
                cartResponse.getCartItems().isEmpty()) {
            throw new InvalidCartException("Cart is empty");
        }

        Order order = new Order();

        order.setCartId(cartResponse.getId());
        order.setCustomerId(customerId);
        order.setStatus(OrderStatus.PENDING_PAYMENT);

        BigDecimal totalAmount = BigDecimal.ZERO;

        // 5. Convert CartItems into OrderItems
        for (CartItemResponse cartItemResponse : cartResponse.getCartItems()) {

            OrderItem orderItem = new OrderItem();
            orderItem.setProductId(cartItemResponse.getProductId());
            orderItem.setProductName(cartItemResponse.getProductName());
            orderItem.setImageUrl(cartItemResponse.getImageUrl());
            orderItem.setQuantity(cartItemResponse.getQuantity());

            // Important: Store price snapshot
            orderItem.setUnitPrice(cartItemResponse.getUnitPrice());

            BigDecimal itemTotal = cartItemResponse.getUnitPrice()
                    .multiply(BigDecimal.valueOf(
                            cartItemResponse.getQuantity()));

            if (cartItemResponse.getQuantity() == null ||
                    cartItemResponse.getQuantity() <= 0) {
                throw new InvalidCartException("Invalid product quantity");
            }

            if (cartItemResponse.getUnitPrice() == null ||
                    cartItemResponse.getUnitPrice().compareTo(BigDecimal.ZERO) < 0) {
                throw new InvalidCartException("Invalid product price");
            }

            orderItem.setSubtotal(itemTotal);

            totalAmount = totalAmount.add(itemTotal);

            order.addOrderItem(orderItem);
        }

        // 6. Set order details
        order.setTotalAmount(totalAmount);

        // 7. Persist order
        Order savedOrder = orderRepository.save(order);

        // 8. Checkout cart
        cartClient.checkoutCart(cartResponse.getId(), cartResponse.getCustomerId());

        return mapToOrderResponse(savedOrder);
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
