package com.campuscourier.parcel.model;

/**
 * Delivery lifecycle of a parcel.
 *
 * An enum (instead of a raw String) guarantees only valid states exist —
 * the compiler rejects typos like "DELIVERD", and switch statements
 * over this type are checked for completeness.
 */
public enum DeliveryStatus {
    /** Parcel registered, waiting to be assigned to a rider. */
    PENDING,
    /** A dispatch rider has been assigned. */
    ASSIGNED,
    /** Rider has collected the parcel from the sender. */
    PICKED_UP,
    /** Parcel is on the way to the destination. */
    IN_TRANSIT,
    /** Parcel handed over to the recipient. */
    DELIVERED,
    /** Registration cancelled before delivery. */
    CANCELLED;

    /**
     * A parcel is ACTIVE while a rider is responsible for it:
     * ASSIGNED, PICKED_UP or IN_TRANSIT. Used for rider-availability
     * rules — a rider with any active parcel must stay unavailable.
     */
    public boolean isActive() {
        return this == ASSIGNED || this == PICKED_UP || this == IN_TRANSIT;
    }

    /**
     * Terminal states: DELIVERED or CANCELLED. Once every parcel of a
     * rider is terminal (or the rider has no parcels), the rider may
     * become available again.
     */
    public boolean isTerminal() {
        return this == DELIVERED || this == CANCELLED;
    }
}
