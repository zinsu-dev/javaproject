package com.campuscourier.common.exception;

/**
 * Deleting a rider who still owns active parcels, or who owns parcel
 * history the foreign key protects. → HTTP 409. History is never
 * silently deleted: the client gets a clear conflict instead.
 */
public class RiderHasActiveParcelsException extends ConflictException {

    public RiderHasActiveParcelsException(String message) {
        super(message);
    }
}
