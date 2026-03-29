package com.project.constants;

/**
 * Test execution modes supported by the NXG framework.
 * Controls how TestNG suite XML is built and dispatched.
 */
public enum TestExecutionMode {
    /** Run all tests in the suite sequentially */
    SEQUENTIAL,
    /** Run test classes in parallel */
    PARALLEL_CLASSES,
    /** Run test methods in parallel */
    PARALLEL_METHODS,
    /** Run test suites in parallel */
    PARALLEL_SUITES,
    /** Run tests in a specific group */
    GROUP,
    /** Run a single specified test method */
    SINGLE_METHOD,
    /** Dry-run: discover tests without executing */
    DRY_RUN
}
