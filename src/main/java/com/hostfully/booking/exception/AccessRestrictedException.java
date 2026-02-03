package com.hostfully.booking.exception;

public class AccessRestrictedException extends RuntimeException {

    public AccessRestrictedException(String message) {
        super(message);
    }
}
