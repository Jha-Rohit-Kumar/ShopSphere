package com.shopsphere.order.exception;

public class CartOwnershipException extends RuntimeException{
    public CartOwnershipException(String message) {
        super(message);
    }
}
