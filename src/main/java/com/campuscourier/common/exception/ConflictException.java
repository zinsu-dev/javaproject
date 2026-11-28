package com.campuscourier.common.exception;

/**
 * Base class for 409 Conflict failures: the request is well-formed, but
 * the current STATE of the system forbids it (unavailable rider, parcel
 * already assigned, duplicate tracking id...). Handled centrally → 409.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
