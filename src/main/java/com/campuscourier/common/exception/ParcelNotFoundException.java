package com.campuscourier.common.exception;

/**
 * A parcel id/tracking code matched nothing. Extends
 * ResourceNotFoundException so the existing 404 handler applies.
 */
public class ParcelNotFoundException extends ResourceNotFoundException {

    public ParcelNotFoundException(String message) {
        super(message);
    }
}
