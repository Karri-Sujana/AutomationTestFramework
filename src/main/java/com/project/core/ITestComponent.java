package com.project.core;

/**
 * Marker + lifecycle contract for all TestComponent classes.
 *
 * <p>A TestComponent groups related page interactions and business-logic
 * steps into a reusable unit that sits between the test script and the
 * page object. This is the "component" layer in the framework's
 * three-tier page model (Script → Component → Page Object).</p>
 *
 * <p>Implementing classes typically:</p>
 * <ul>
 *   <li>Receive a page-object instance via constructor</li>
 *   <li>Expose high-level action methods (e.g. {@code loginAsAdmin()})</li>
 *   <li>Delegate low-level element interactions to the page object</li>
 * </ul>
 */
public interface ITestComponent {

    /**
     * Perform component-level setup (navigate, precondition checks, etc.).
     * Called automatically by the framework before test methods that use
     * this component.
     */
    void setup();

    /**
     * Perform component-level teardown (logout, cleanup state, etc.).
     * Called automatically by the framework after test methods finish.
     */
    void teardown();

    /**
     * Human-readable component name used in reporting.
     *
     * @return component name, e.g. "Login Component"
     */
    String getComponentName();
}
