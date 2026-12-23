package com.shopsphere.order.service;

import com.shopsphere.order.client.CartClient;
import com.shopsphere.order.dto.request.CreateOrderRequest;
import com.shopsphere.order.dto.response.CartItemResponse;
import com.shopsphere.order.dto.response.CartResponse;
import com.shopsphere.order.dto.response.OrderResponse;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.entity.OrderItem;
import com.shopsphere.order.repository.OrderRepository;
import org.springframework.stereotype.Service;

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

    public OrderResponse createOrder(UUID customerId, CreateOrderRequest request) {

        CartResponse cartResponse = cartClient.getCartById(request.getCartId());

        Order order = new Order();

        order.setCartId(cartResponse.getId());
        order.setCustomerId(cartResponse.getCustomerId());

        List<OrderItem> orderItems = new ArrayList<>();

        for (CartItemResponse cartItemResponse : cartResponse.getCartItems()) {

            OrderItem orderItem = new OrderItem();

            orderItem.setImageUrl(cartItemResponse.getImageUrl());
            orderItem.setProductId(cartItemResponse.getProductId());
            orderItem.setProductName(cartItemResponse.getProductName());
            orderItem.setQuantity(cartItemResponse.getQuantity());

            orderItems.add(orderItem);
        }

        order.setOrderItems(orderItems);

        Order savedOrder = orderRepository.save(order);

        return null;
    }
}
