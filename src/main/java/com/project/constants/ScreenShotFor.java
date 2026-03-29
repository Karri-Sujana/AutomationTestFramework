package com.project.constants;

/**
 * Controls when screenshots are captured during test execution.
 */
public enum ScreenShotFor {
    /** Capture screenshot only when a test passes */
    PASS,
    /** Capture screenshot only when a test fails */
    FAIL,
    /** Capture screenshot for both pass and fail */
    BOTH,
    /** Never capture screenshots */
    NONE
}
