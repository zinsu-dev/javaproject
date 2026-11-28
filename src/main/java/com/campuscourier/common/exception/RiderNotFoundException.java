package com.campuscourier.common.exception;

/**
 * A rider id matched nothing. Extends ResourceNotFoundException so the
 * existing 404 handler applies.
 */
public class RiderNotFoundException extends ResourceNotFoundException {

    public RiderNotFoundException(String message) {
        super(message);
    }
}
