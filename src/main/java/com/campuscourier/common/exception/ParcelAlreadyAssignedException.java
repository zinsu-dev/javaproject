package com.campuscourier.common.exception;

/**
 * Assignment attempted on a parcel that is not PENDING (already assigned
 * or otherwise in/active past delivery). → HTTP 409.
 */
public class ParcelAlreadyAssignedException extends ConflictException {

    public ParcelAlreadyAssignedException(String message) {
        super(message);
    }
}
