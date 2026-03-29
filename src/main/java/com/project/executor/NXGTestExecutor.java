package com.project.executor;

import com.project.constants.TestExecutionMode;
import com.project.engine.ExecutionEngine;
import com.project.utils.LoggerManager;

import java.util.Arrays;
import java.util.List;

/**
 * Main programmatic entry point for NXG test execution.
 *
 * <p>Provides a high-level API that combines discovery, selection,
 * and execution in a single fluent call chain. This is what CI/CD
 * pipelines and IDE run configurations should invoke.</p>
 *
 * <p>Usage examples:</p>
 * <pre>
 *   // Run all smoke tests in parallel
 *   NXGTestExecutor.builder()
 *       .fromPackage("com.project.tests")
 *       .withGroup("smoke")
 *       .withMode(TestExecutionMode.PARALLEL_METHODS)
 *       .withThreads(5)
 *       .run("Smoke Suite");
 *
 *   // Run specific classes sequentially
 *   NXGTestExecutor.builder()
 *       .fromClasses("com.project.tests.LoginTest", "com.project.tests.CheckoutTest")
 *       .run("Login + Checkout");
 * </pre>
 */
public class NXGTestExecutor {

    private final TestMethodSelector selector = new TestMethodSelector();
    private final ExecutionEngine    engine   = new ExecutionEngine();

    private NXGTestExecutor() {}

    public static NXGTestExecutor builder() {
        return new NXGTestExecutor();
    }

    // ------------------------------------------------------------------ //
    //  Discovery configuration
    // ------------------------------------------------------------------ //

    public NXGTestExecutor fromPackage(String basePackage) {
        selector.fromPackage(basePackage);
        return this;
    }

    public NXGTestExecutor fromClasses(String... classNames) {
        selector.fromClasses(Arrays.asList(classNames));
        return this;
    }

    public NXGTestExecutor fromClasses(List<String> classNames) {
        selector.fromClasses(classNames);
        return this;
    }

    // ------------------------------------------------------------------ //
    //  Selection filters
    // ------------------------------------------------------------------ //

    public NXGTestExecutor withGroup(String group) {
        selector.withGroup(group);
        return this;
    }

    public NXGTestExecutor excludeGroup(String group) {
        selector.excludeGroup(group);
        return this;
    }

    public NXGTestExecutor withMethod(String methodName) {
        selector.withMethod(methodName);
        return this;
    }

    // ------------------------------------------------------------------ //
    //  Execution configuration
    // ------------------------------------------------------------------ //

    public NXGTestExecutor withMode(TestExecutionMode mode) {
        engine.withExecutionMode(mode);
        return this;
    }

    public NXGTestExecutor withThreads(int threads) {
        engine.withThreadCount(threads);
        return this;
    }

    public NXGTestExecutor withSuiteName(String name) {
        engine.withSuiteName(name);
        return this;
    }

    // ------------------------------------------------------------------ //
    //  Execution
    // ------------------------------------------------------------------ //

    /**
     * Select tests and run them with the given suite name.
     *
     * @param suiteName name shown in the report header
     */
    public void run(String suiteName) {
        selector.logSummary();

        List<String> classNames = selector.selectClassNames();
        if (classNames.isEmpty()) {
            LoggerManager.warn("NXGTestExecutor: no test classes matched the selection criteria. Aborting.");
            return;
        }

        engine.withSuiteName(suiteName)
              .addTestClasses(classNames)
              .run(suiteName);
    }

    /**
     * Run using the suite name already set via {@link #withSuiteName}.
     */
    public void run() {
        run("NXG Automation Suite");
    }
}
