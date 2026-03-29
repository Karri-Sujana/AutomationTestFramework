package com.project.utils;

import java.util.Random;
import java.util.UUID;

/**
 * Miscellaneous test utility methods — random data generation,
 * string helpers, and test context utilities.
 */
public final class TestUtility {

    private static final Random RANDOM = new Random();
    private static final String ALPHA  = "abcdefghijklmnopqrstuvwxyz";
    private static final String DIGITS = "0123456789";

    private TestUtility() {}

    /** Generate a random alphabetic string of given length. */
    public static String randomAlpha(int length) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(ALPHA.charAt(RANDOM.nextInt(ALPHA.length())));
        }
        return sb.toString();
    }

    /** Generate a random numeric string of given length. */
    public static String randomNumeric(int length) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(DIGITS.charAt(RANDOM.nextInt(DIGITS.length())));
        }
        return sb.toString();
    }

    /** Generate a random alphanumeric string. */
    public static String randomAlphanumeric(int length) {
        String pool = ALPHA + DIGITS;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(pool.charAt(RANDOM.nextInt(pool.length())));
        }
        return sb.toString();
    }

    /** Generate a unique email address for test accounts. */
    public static String randomEmail() {
        return "test_" + randomAlphanumeric(8) + "@nxgtest.com";
    }

    /** Generate a UUID string. */
    public static String uuid() {
        return UUID.randomUUID().toString();
    }

    /** Generate a random integer between min (inclusive) and max (inclusive). */
    public static int randomInt(int min, int max) {
        return min + RANDOM.nextInt(max - min + 1);
    }

    /** Safely pause thread execution (use SmartWaitEngine for Selenium waits). */
    public static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Return true if both strings are equal, case-insensitive and trimmed. */
    public static boolean equalsIgnoreCaseTrimmed(String a, String b) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        return a.trim().equalsIgnoreCase(b.trim());
    }

    /** Mask a sensitive string for logging (shows only first 3 and last 3 chars). */
    public static String mask(String value) {
        if (value == null || value.length() <= 6) return "***";
        return value.substring(0, 3) + "***" + value.substring(value.length() - 3);
    }

    /** Return the current thread name + ID — useful for parallel test logs. */
    public static String threadInfo() {
        Thread t = Thread.currentThread();
        return t.getName() + "[" + t.getId() + "]";
    }
}
