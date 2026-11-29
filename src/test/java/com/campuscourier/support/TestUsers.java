package com.campuscourier.support;

import com.campuscourier.user.model.User;
import com.campuscourier.user.model.UserRole;

/**
 * Ready-made users for tests. Emails are unique per role so ownership
 * checks (which compare emails) behave like production.
 */
public final class TestUsers {

    private TestUsers() {
    }

    public static User customer() {
        return new User("Test Customer", "customer@test.local", "hashed-password", UserRole.CUSTOMER);
    }

    public static User otherCustomer() {
        return new User("Other Customer", "other@test.local", "hashed-password", UserRole.CUSTOMER);
    }

    public static User admin() {
        return new User("Test Admin", "admin@test.local", "hashed-password", UserRole.ADMIN);
    }

    public static User riderUser() {
        return new User("Test Rider", "rider@test.local", "hashed-password", UserRole.RIDER);
    }
}
