package com.project.assertions;

import com.project.reporting.ReportManager;
import com.project.utils.LoggerManager;
import org.testng.Assert;

import java.util.Collection;
import java.util.List;

/**
 * Centralised assertion library that integrates with the reporting layer.
 *
 * <p>Every assertion logs a PASS or FAIL entry to the active
 * {@link ReportManager} in addition to invoking the underlying TestNG
 * {@link Assert}. This ensures every assertion produces a visible
 * step in the HTML report — not just a pass/fail at test level.</p>
 *
 * <p>Usage:</p>
 * <pre>
 *   AssertFunctions.assertEquals(actual, "John", "Username should be John");
 *   AssertFunctions.assertTrue(loginPage.isLoggedIn(), "User should be logged in");
 * </pre>
 */
public final class AssertFunctions {

    private static final ReportManager REPORT = ReportManager.getInstance();

    private AssertFunctions() {}

    // ------------------------------------------------------------------ //
    //  Equality
    // ------------------------------------------------------------------ //

    public static void assertEquals(Object actual, Object expected, String message) {
        try {
            Assert.assertEquals(actual, expected, message);
            pass(message + " | Expected: [" + expected + "] | Actual: [" + actual + "]");
        } catch (AssertionError e) {
            fail(message + " | Expected: [" + expected + "] | Actual: [" + actual + "]", e);
            throw e;
        }
    }

    public static void assertEquals(String actual, String expected, String message) {
        assertEquals((Object) actual, (Object) expected, message);
    }

    public static void assertNotEquals(Object actual, Object unexpected, String message) {
        try {
            Assert.assertNotEquals(actual, unexpected, message);
            pass(message + " | Values are different as expected");
        } catch (AssertionError e) {
            fail(message + " | Values should differ but both are: [" + actual + "]", e);
            throw e;
        }
    }

    // ------------------------------------------------------------------ //
    //  Boolean
    // ------------------------------------------------------------------ //

    public static void assertTrue(boolean condition, String message) {
        try {
            Assert.assertTrue(condition, message);
            pass(message);
        } catch (AssertionError e) {
            fail(message + " | Condition was false", e);
            throw e;
        }
    }

    public static void assertFalse(boolean condition, String message) {
        try {
            Assert.assertFalse(condition, message);
            pass(message);
        } catch (AssertionError e) {
            fail(message + " | Condition was true (expected false)", e);
            throw e;
        }
    }

    // ------------------------------------------------------------------ //
    //  Null checks
    // ------------------------------------------------------------------ //

    public static void assertNotNull(Object object, String message) {
        try {
            Assert.assertNotNull(object, message);
            pass(message + " | Object is not null");
        } catch (AssertionError e) {
            fail(message + " | Object was null", e);
            throw e;
        }
    }

    public static void assertNull(Object object, String message) {
        try {
            Assert.assertNull(object, message);
            pass(message + " | Object is null as expected");
        } catch (AssertionError e) {
            fail(message + " | Object was not null: [" + object + "]", e);
            throw e;
        }
    }

    // ------------------------------------------------------------------ //
    //  String assertions
    // ------------------------------------------------------------------ //

    public static void assertContains(String actual, String expectedSubstring, String message) {
        try {
            Assert.assertTrue(
                actual != null && actual.contains(expectedSubstring),
                message + " | Expected [" + actual + "] to contain [" + expectedSubstring + "]"
            );
            pass(message + " | String contains expected value");
        } catch (AssertionError e) {
            fail(message + " | [" + actual + "] does not contain [" + expectedSubstring + "]", e);
            throw e;
        }
    }

    public static void assertNotContains(String actual, String unexpected, String message) {
        try {
            Assert.assertFalse(
                actual != null && actual.contains(unexpected),
                message
            );
            pass(message + " | String does not contain unexpected value");
        } catch (AssertionError e) {
            fail(message + " | [" + actual + "] unexpectedly contains [" + unexpected + "]", e);
            throw e;
        }
    }

    public static void assertStartsWith(String actual, String prefix, String message) {
        try {
            Assert.assertTrue(actual != null && actual.startsWith(prefix), message);
            pass(message + " | String starts with expected prefix");
        } catch (AssertionError e) {
            fail(message + " | [" + actual + "] does not start with [" + prefix + "]", e);
            throw e;
        }
    }

    public static void assertEndsWith(String actual, String suffix, String message) {
        try {
            Assert.assertTrue(actual != null && actual.endsWith(suffix), message);
            pass(message + " | String ends with expected suffix");
        } catch (AssertionError e) {
            fail(message + " | [" + actual + "] does not end with [" + suffix + "]", e);
            throw e;
        }
    }

    public static void assertMatchesRegex(String actual, String regex, String message) {
        try {
            Assert.assertTrue(actual != null && actual.matches(regex), message);
            pass(message + " | String matches regex");
        } catch (AssertionError e) {
            fail(message + " | [" + actual + "] does not match pattern [" + regex + "]", e);
            throw e;
        }
    }

    public static void assertEqualsIgnoreCase(String actual, String expected, String message) {
        try {
            Assert.assertTrue(
                actual != null && actual.equalsIgnoreCase(expected),
                message
            );
            pass(message + " | Strings equal (case-insensitive)");
        } catch (AssertionError e) {
            fail(message + " | Expected [" + expected + "] but got [" + actual + "] (case-insensitive)", e);
            throw e;
        }
    }

    // ------------------------------------------------------------------ //
    //  Numeric
    // ------------------------------------------------------------------ //

    public static void assertGreaterThan(double actual, double threshold, String message) {
        try {
            Assert.assertTrue(actual > threshold,
                message + " | " + actual + " should be > " + threshold);
            pass(message);
        } catch (AssertionError e) {
            fail(message + " | " + actual + " is not > " + threshold, e);
            throw e;
        }
    }

    public static void assertLessThan(double actual, double threshold, String message) {
        try {
            Assert.assertTrue(actual < threshold,
                message + " | " + actual + " should be < " + threshold);
            pass(message);
        } catch (AssertionError e) {
            fail(message + " | " + actual + " is not < " + threshold, e);
            throw e;
        }
    }

    public static void assertInRange(double actual, double min, double max, String message) {
        try {
            Assert.assertTrue(actual >= min && actual <= max,
                message + " | " + actual + " should be in [" + min + ", " + max + "]");
            pass(message);
        } catch (AssertionError e) {
            fail(message + " | " + actual + " not in range [" + min + ", " + max + "]", e);
            throw e;
        }
    }

    // ------------------------------------------------------------------ //
    //  Collection
    // ------------------------------------------------------------------ //

    public static void assertCollectionSize(Collection<?> collection, int expectedSize, String message) {
        try {
            int actual = collection == null ? 0 : collection.size();
            Assert.assertEquals(actual, expectedSize, message);
            pass(message + " | Collection size: " + expectedSize);
        } catch (AssertionError e) {
            fail(message + " | Expected size " + expectedSize
                + " but got " + (collection == null ? 0 : collection.size()), e);
            throw e;
        }
    }

    public static void assertCollectionNotEmpty(Collection<?> collection, String message) {
        try {
            Assert.assertFalse(collection == null || collection.isEmpty(), message);
            pass(message + " | Collection is not empty");
        } catch (AssertionError e) {
            fail(message + " | Collection was empty or null", e);
            throw e;
        }
    }

    public static <T> void assertCollectionContains(Collection<T> collection, T item, String message) {
        try {
            Assert.assertTrue(collection != null && collection.contains(item), message);
            pass(message + " | Collection contains: [" + item + "]");
        } catch (AssertionError e) {
            fail(message + " | Collection does not contain: [" + item + "]", e);
            throw e;
        }
    }

    // ------------------------------------------------------------------ //
    //  Soft assertion (collect all failures, report at end)
    // ------------------------------------------------------------------ //

    /**
     * Soft assert: collect failures without stopping the test immediately.
     * Call {@link #assertAllSoft()} at end of test to trigger failure if any failed.
     */
    public static class SoftAssert {
        private final org.testng.asserts.SoftAssert soft = new org.testng.asserts.SoftAssert();

        public void assertEquals(Object actual, Object expected, String msg) {
            REPORT.logStep("SoftAssert: " + msg);
            soft.assertEquals(actual, expected, msg);
        }

        public void assertTrue(boolean condition, String msg) {
            REPORT.logStep("SoftAssert: " + msg);
            soft.assertTrue(condition, msg);
        }

        public void assertAll() {
            soft.assertAll();
        }
    }

    // ------------------------------------------------------------------ //
    //  Private logging helpers
    // ------------------------------------------------------------------ //

    private static void pass(String message) {
        LoggerManager.assertPass(message, "", "");
        try { REPORT.logStep("[PASS] " + message); } catch (Exception ignored) {}
    }

    private static void fail(String message, AssertionError e) {
        LoggerManager.assertFail(message, "", "");
        try { REPORT.logFail(message, e); } catch (Exception ignored) {}
    }
}
