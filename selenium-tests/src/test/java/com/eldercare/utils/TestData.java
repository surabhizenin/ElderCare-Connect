package com.eldercare.utils;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

/** Generates unique test data so tests can be re-run without clearing the database. */
public final class TestData {
    private TestData() {}

    private static final AtomicInteger COUNTER = new AtomicInteger();
    public static final String PASSWORD = "Test@1234";

    public static String uniqueEmail(String role) {
        return role + "_" + System.currentTimeMillis() + "_" + COUNTER.incrementAndGet() + "@eldercare-test.com";
    }

    public static String uniqueText(String prefix) {
        return prefix + " #" + System.currentTimeMillis() + COUNTER.incrementAndGet();
    }

    /** ISO date (yyyy-MM-dd) N days from today; the backend rejects past dates. */
    public static String isoDatePlusDays(int days) {
        return LocalDate.now().plusDays(days).toString();
    }
}
