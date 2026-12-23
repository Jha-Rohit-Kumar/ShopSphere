package com.shopsphere.order.exception;

public class InvalidCartException extends RuntimeException{
    public InvalidCartException(String message) {
        super(message);
    }
}