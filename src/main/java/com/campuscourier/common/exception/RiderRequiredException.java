package com.campuscourier.common.exception;

/**
 * Delivery progression (PICKED_UP / IN_TRANSIT / DELIVERED) attempted on
 * a parcel with no rider. Only CANCELLED and the assignment flow may
 * touch a riderless parcel. → HTTP 409.
 */
public class RiderRequiredException extends ConflictException {

    public RiderRequiredException(String message) {
        super(message);
    }
}
