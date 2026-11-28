package com.campuscourier.common.exception;

/**
 * A status change the lifecycle forbids (skipped step, backwards move,
 * change from a terminal state, or ASSIGNED without a rider...).
 * → HTTP 409: the request is understood, the current state forbids it.
 */
public class InvalidStatusTransitionException extends ConflictException {

    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}
