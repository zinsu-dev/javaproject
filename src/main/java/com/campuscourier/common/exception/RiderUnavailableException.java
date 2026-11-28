package com.campuscourier.common.exception;

/**
 * Assignment attempted on a rider who is currently unavailable
 * (handling another active parcel). → HTTP 409.
 */
public class RiderUnavailableException extends ConflictException {

    public RiderUnavailableException(String message) {
        super(message);
    }
}
