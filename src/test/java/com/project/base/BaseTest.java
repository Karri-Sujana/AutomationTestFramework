package com.project.base;

import com.project.config.ConfigManager;
import com.project.driver.BrowserManager;
import com.project.driver.DriverManager;
import com.project.engine.FailedDataStore;
import com.project.engine.FrameworkInitializer;
import com.project.engine.TestManager;
import com.project.reporting.ReportManager;
import com.project.utils.LoggerManager;
import org.openqa.selenium.WebDriver;
import org.testng.ITestResult;
import org.testng.annotations.*;

import java.lang.reflect.Method;

/**
 * BaseTest — central lifecycle coordinator for all test scripts.
 *
 * PART 3 — Flexible Browser Lifecycle:
 *   Reads driver.lifecycle from config.properties:
 *
 *   suite  → @BeforeSuite  creates driver, @AfterSuite  quits
 *   class  → @BeforeClass  creates driver, @AfterClass  quits
 *   method → @BeforeMethod creates driver, @AfterMethod quits (DEFAULT)
 *
 *   All modes use ThreadLocal<WebDriver> via DriverManager for parallel safety.
 *
 * RULE: ALL lifecycle annotations (@BeforeSuite/@AfterSuite/@BeforeClass/
 *       @AfterClass/@BeforeMethod/@AfterMethod) exist ONLY in this class.
 */
public abstract class BaseTest {

    protected WebDriver        driver;
    protected final ReportManager report = ReportManager.getInstance();
    protected final ConfigManager config = ConfigManager.getInstance();

    // ================================================================== //
    //  Suite lifecycle
    // ================================================================== //

    @BeforeSuite(alwaysRun = true)
    public final void suiteSetup() {
        FrameworkInitializer.initialise(this.getClass().getSimpleName() + " Suite");
        LoggerManager.banner("Suite Starting: " + this.getClass().getSimpleName());

        if (TestManager.isSuiteLifecycle()) {
            TestManager.initSuiteDriver();
            driver = DriverManager.getDriver();
            LoggerManager.info("[Lifecycle] driver.lifecycle=suite — driver opened once for entire suite");
        }
    }

    @AfterSuite(alwaysRun = true)
    public final void suiteTeardown() {
        if (TestManager.isSuiteLifecycle()) {
            TestManager.quitSuiteDriver();
        }
        FailedDataStore.flush();  // write failedData.json
        LoggerManager.banner("Suite Complete");
        FrameworkInitializer.shutdown();  // flush + auto-open report
    }

    // ================================================================== //
    //  Class lifecycle
    // ================================================================== //

    @BeforeClass(alwaysRun = true)
    public final void classSetup() {
        if (TestManager.isClassLifecycle()) {
            TestManager.initClassDriver(this.getClass().getSimpleName());
            driver = DriverManager.getDriver();
            LoggerManager.info("[Lifecycle] driver.lifecycle=class — driver opened for class: "
                + this.getClass().getSimpleName());
        }
        beforeClass();
    }

    @AfterClass(alwaysRun = true)
    public final void classTeardown() {
        afterClass();
        if (TestManager.isClassLifecycle()) {
            TestManager.quitClassDriver(this.getClass().getSimpleName());
        }
    }

    protected void beforeClass() {}
    protected void afterClass()  {}

    // ================================================================== //
    //  Method lifecycle
    // ================================================================== //

    @BeforeMethod(alwaysRun = true)
    public final void beforeMethod(Method method) {
        TestManager.beforeTest(method.getName(), this.getClass().getName());
        if (TestManager.isMethodLifecycle()) {
            // method lifecycle: driver was just created in TestManager.beforeTest
        }
        // Expose driver reference to subclasses regardless of lifecycle
        if (DriverManager.hasDriver()) driver = DriverManager.getDriver();
        beforeEachTest(method);
    }

    @AfterMethod(alwaysRun = true)
    public final void afterMethod(ITestResult result) {
        afterEachTest(result);
        TestManager.afterTest(result);
        driver = null;
    }

    protected void beforeEachTest(Method method)      {}
    protected void afterEachTest(ITestResult result)  {}

    // ================================================================== //
    //  Helpers
    // ================================================================== //

    protected void step(String description) {
        LoggerManager.step(description);
        report.logStep(description);
    }

    protected void category(String c) { report.addCategory(c); }
    protected void author(String a)   { report.setAuthor(a);    }

    protected void openBaseUrl() {
        BrowserManager.navigateTo(config.getBaseUrl());
    }
}
