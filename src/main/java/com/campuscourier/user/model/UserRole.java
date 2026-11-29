package com.campuscourier.user.model;

/**
 * Application roles. Assigned once at account creation and never
 * self-serviceable: public registration always yields CUSTOMER.
 */
public enum UserRole {
    ADMIN,
    RIDER,
    CUSTOMER
}
