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
import com.shopsphere.order.repository.OrderRepository;
import org.springframework.stereotype.Service;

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
            throw new RuntimeException("Cart is empty");
        }

        Order order = new Order();

        order.setCartId(cartResponse.getId());
        order.setCustomerId(customerId);
        order.setStatus(OrderStatus.PENDING_PAYMENT);

        List<OrderItem> orderItems = new ArrayList<>();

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

            orderItem.setSubtotal(itemTotal);

            totalAmount = totalAmount.add(itemTotal);

            order.addOrderItem(orderItem);
        }

        // 6. Set order details
        order.setTotalAmount(totalAmount);

        // 7. Persist order
        Order savedOrder = orderRepository.save(order);

        // 8. Build response
        OrderResponse orderResponse = new OrderResponse();

        orderResponse.setId(savedOrder.getId());
        orderResponse.setCartId(savedOrder.getCartId());
        orderResponse.setCustomerId(savedOrder.getCustomerId());
        orderResponse.setItems(savedOrder.getOrderItems());
        orderResponse.setStatus(savedOrder.getStatus());
        orderResponse.setTotalAmount(savedOrder.getTotalAmount());

        return orderResponse;
    }
}
