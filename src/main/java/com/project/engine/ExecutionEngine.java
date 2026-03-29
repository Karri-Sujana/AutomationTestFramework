package com.project.engine;

import com.project.config.ConfigManager;
import com.project.constants.TestExecutionMode;
import com.project.utils.LoggerManager;
import org.testng.TestNG;
import org.testng.xml.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Programmatic TestNG execution engine.
 *
 * <p>Builds a complete {@link XmlSuite} at runtime from configuration,
 * removing the need for a static testng.xml file. Supports all
 * {@link TestExecutionMode} variants.</p>
 *
 * <p>Usage:</p>
 * <pre>
 *   ExecutionEngine engine = new ExecutionEngine();
 *   engine.addTestClass("com.project.tests.LoginTest");
 *   engine.addTestClass("com.project.tests.CheckoutTest");
 *   engine.run("Regression Suite");
 * </pre>
 */
public class ExecutionEngine {

    private final ConfigManager config;
    private final List<String> testClasses = new ArrayList<>();
    private final List<String> includedGroups = new ArrayList<>();
    private final List<String> excludedGroups = new ArrayList<>();
    private String suiteName  = "NXG Automation Suite";
    private String testName   = "Test Run";
    private int threadCount;
    private TestExecutionMode executionMode;

    public ExecutionEngine() {
        this.config        = ConfigManager.getInstance();
        this.threadCount   = config.getParallelThreadCount();
        this.executionMode = config.getExecutionMode();
    }

    // ------------------------------------------------------------------ //
    //  Builder API
    // ------------------------------------------------------------------ //

    public ExecutionEngine withSuiteName(String suiteName) {
        this.suiteName = suiteName;
        return this;
    }

    public ExecutionEngine withTestName(String testName) {
        this.testName = testName;
        return this;
    }

    public ExecutionEngine withExecutionMode(TestExecutionMode mode) {
        this.executionMode = mode;
        return this;
    }

    public ExecutionEngine withThreadCount(int count) {
        this.threadCount = count;
        return this;
    }

    public ExecutionEngine addTestClass(String fullyQualifiedClassName) {
        testClasses.add(fullyQualifiedClassName);
        return this;
    }

    public ExecutionEngine addTestClasses(List<String> classes) {
        testClasses.addAll(classes);
        return this;
    }

    public ExecutionEngine includeGroup(String group) {
        includedGroups.add(group);
        return this;
    }

    public ExecutionEngine excludeGroup(String group) {
        excludedGroups.add(group);
        return this;
    }

    // ------------------------------------------------------------------ //
    //  Execution
    // ------------------------------------------------------------------ //

    /**
     * Build the XML suite and execute it via the TestNG programmatic API.
     */
    public void run() {
        run(suiteName);
    }

    /**
     * Build and run with the given suite name.
     */
    public void run(String suiteNameOverride) {
        FrameworkInitializer.initialise(suiteNameOverride);

        XmlSuite suite = buildSuite(suiteNameOverride);
        LoggerManager.info("ExecutionEngine: launching suite '" + suiteNameOverride
            + "' with " + testClasses.size() + " class(es), mode=" + executionMode);

        TestNG testng = new TestNG();
        testng.setXmlSuites(Collections.singletonList(suite));
        testng.run();

        FrameworkInitializer.shutdown();
    }

    // ------------------------------------------------------------------ //
    //  Suite XML construction
    // ------------------------------------------------------------------ //

    private XmlSuite buildSuite(String name) {
        XmlSuite suite = new XmlSuite();
        suite.setName(name);
        suite.setVerbose(2);

        applyParallelSettings(suite);

        XmlTest test = new XmlTest(suite);
        test.setName(testName);

        // Groups
        if (!includedGroups.isEmpty()) {
            XmlGroups xmlGroups = new XmlGroups();
            XmlRun    xmlRun    = new XmlRun();
            includedGroups.forEach(xmlRun::onInclude);
            excludedGroups.forEach(xmlRun::onExclude);
            xmlGroups.setRun(xmlRun);
            test.setGroups(xmlGroups);
        }

        // Classes
        List<XmlClass> xmlClasses = new ArrayList<>();
        for (String className : testClasses) {
            try {
                Class.forName(className); // validate the class exists
                xmlClasses.add(new XmlClass(className));
            } catch (ClassNotFoundException e) {
                LoggerManager.error("Class not found, skipping: " + className);
            }
        }
        test.setXmlClasses(xmlClasses);

        // Add retry listener
        List<String> listeners = new ArrayList<>();
        listeners.add("com.project.utils.RetryAnalyzer");
        suite.setListeners(listeners);

        return suite;
    }

    private void applyParallelSettings(XmlSuite suite) {
        switch (executionMode) {
            case PARALLEL_METHODS:
                suite.setParallel(XmlSuite.ParallelMode.METHODS);
                suite.setThreadCount(threadCount);
                break;
            case PARALLEL_CLASSES:
                suite.setParallel(XmlSuite.ParallelMode.CLASSES);
                suite.setThreadCount(threadCount);
                break;
            case PARALLEL_SUITES:
                suite.setParallel(XmlSuite.ParallelMode.TESTS);
                suite.setThreadCount(threadCount);
                break;
            case SEQUENTIAL:
            default:
                suite.setParallel(XmlSuite.ParallelMode.NONE);
                break;
        }
        LoggerManager.debug("Parallel mode: " + executionMode
            + (executionMode != TestExecutionMode.SEQUENTIAL
               ? " | Threads: " + threadCount : ""));
    }

    // ------------------------------------------------------------------ //
    //  Accessors
    // ------------------------------------------------------------------ //

    public List<String> getTestClasses() {
        return Collections.unmodifiableList(testClasses);
    }
}
