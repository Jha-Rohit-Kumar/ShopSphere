package com.shopsphere.cart.repository;

import com.shopsphere.cart.entity.Cart;
import com.shopsphere.cart.enums.CartStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CartRepository extends JpaRepository<Cart, UUID> {

    @EntityGraph(attributePaths = "cartItems")
    Optional<Cart> findByCustomerIdAndStatus(UUID customerId, CartStatus status);

    @Modifying
    @Query("""
    UPDATE Cart c
    SET c.status = :newStatus
    WHERE c.id = :cartId
    AND c.customerId = :customerId
    AND c.status = :currentStatus
""")
    int updateCartStatus(
            @Param("cartId") UUID cartId,
            @Param("customerId") UUID customerId,
            @Param("currentStatus") CartStatus currentStatus,
            @Param("newStatus") CartStatus newStatus
    );

    @Query("""
        SELECT c FROM Cart c
        LEFT JOIN FETCH c.cartItems
        WHERE c.id = :id
    """)
    Optional<Cart> findByIdWithItems(@Param("id") UUID id);

}