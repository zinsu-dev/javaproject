package com.campuscourier.common.exception;

/**
 * Raised when a generated tracking ID collides with an existing one.
 * A ConflictException → HTTP 409.
 * (Astronomically rare — 16^8 combinations — but specified, so explicit.)
 */
public class DuplicateTrackingIdException extends ConflictException {

    public DuplicateTrackingIdException(String message) {
        super(message);
    }
}
