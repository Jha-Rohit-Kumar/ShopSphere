package com.shopsphere.order.service;

import com.shopsphere.order.client.CartClient;
import com.shopsphere.order.dto.request.CreateOrderRequest;
import com.shopsphere.order.dto.response.CartItemResponse;
import com.shopsphere.order.dto.response.CartResponse;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.entity.OrderItem;
import com.shopsphere.order.enums.CartStatus;
import com.shopsphere.order.enums.OrderStatus;
import com.shopsphere.order.exception.CartOwnershipException;
import com.shopsphere.order.exception.InvalidCartException;
import com.shopsphere.order.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class OrderCreationService {

    private final CartClient cartClient;
    private final OrderRepository orderRepository;

    public OrderCreationService(
            CartClient cartClient,
            OrderRepository orderRepository) {
        this.cartClient = cartClient;
        this.orderRepository = orderRepository;
    }

    @Transactional
    public Order createNewOrder(
            UUID customerId,
            CreateOrderRequest request,
            UUID idempotencyKey) {

        // 5. Build Order and OrderItems
        // 6. Calculate total amount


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
            orderItem.setSku(cartItemResponse.getSku());

            if (cartItemResponse.getUnitPrice() == null ||
                    cartItemResponse.getUnitPrice().compareTo(BigDecimal.ZERO) < 0) {
                throw new InvalidCartException("Invalid product price");
            }

            // Important: Store price snapshot
            orderItem.setUnitPrice(cartItemResponse.getUnitPrice());

            if (cartItemResponse.getQuantity() <= 0) {
                throw new InvalidCartException("Invalid product quantity");
            }

            BigDecimal itemTotal = cartItemResponse.getUnitPrice()
                    .multiply(BigDecimal.valueOf(
                            cartItemResponse.getQuantity()));

            orderItem.setSubtotal(itemTotal);

            totalAmount = totalAmount.add(itemTotal);

            order.addOrderItem(orderItem);
        }

        // 6. Set order details
        order.setTotalAmount(totalAmount);
        // Generate order number
        order.setOrderNumber(generateOrderNumber());
        // Set idempotency key
        order.setIdempotencyKey(idempotencyKey);

        // Force INSERT and unique constraint validation now
        Order savedOrder = orderRepository.saveAndFlush(order);

        // Checkout only after the order insert succeeds
        cartClient.checkoutCart(customerId, cartResponse.getId());

        return savedOrder;
    }

    private String generateOrderNumber() {
        return "ORD-" + UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase();
    }
}
