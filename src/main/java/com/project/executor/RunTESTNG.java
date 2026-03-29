package com.project.executor;

import com.project.constants.TestExecutionMode;
import com.project.engine.ExecutionEngine;
import com.project.engine.FrameworkInitializer;
import com.project.utils.LoggerManager;
import org.testng.TestNG;
import org.testng.xml.XmlSuite;

import java.util.Arrays;
import java.util.List;

/**
 * Thin runner that wraps {@link ExecutionEngine} for use with Maven Surefire,
 * IDE TestNG run configurations, or CI triggers that prefer XML suite files.
 *
 * <p>Can operate in two modes:</p>
 * <ol>
 *   <li><strong>XML mode</strong>: point Maven Surefire at a testng.xml file
 *       — the framework will still initialise correctly via TestNG listeners.</li>
 *   <li><strong>Programmatic mode</strong>: call {@code RunTESTNG.execute(...)}
 *       from a main method or CI script.</li>
 * </ol>
 *
 * <p>Maven Surefire config (pom.xml):</p>
 * <pre>
 *   &lt;plugin&gt;
 *     &lt;groupId&gt;org.apache.maven.plugins&lt;/groupId&gt;
 *     &lt;artifactId&gt;maven-surefire-plugin&lt;/artifactId&gt;
 *     &lt;version&gt;3.1.2&lt;/version&gt;
 *     &lt;configuration&gt;
 *       &lt;suiteXmlFiles&gt;
 *         &lt;suiteXmlFile&gt;testng.xml&lt;/suiteXmlFile&gt;
 *       &lt;/suiteXmlFiles&gt;
 *     &lt;/configuration&gt;
 *   &lt;/plugin&gt;
 * </pre>
 */
public class RunTESTNG {

    private RunTESTNG() {}

    /**
     * Execute a set of test classes programmatically.
     *
     * @param suiteName  report / suite label
     * @param mode       execution mode (parallel strategy)
     * @param threads    thread pool size (ignored for SEQUENTIAL)
     * @param classNames fully-qualified test class names
     */
    public static void execute(String suiteName, TestExecutionMode mode,
                               int threads, String... classNames) {
        FrameworkInitializer.initialise(suiteName);

        ExecutionEngine engine = new ExecutionEngine()
            .withSuiteName(suiteName)
            .withExecutionMode(mode)
            .withThreadCount(threads)
            .addTestClasses(Arrays.asList(classNames));

        engine.run(suiteName);
    }

    /**
     * Execute from an existing testng.xml file path.
     *
     * @param xmlPath  absolute or relative path to testng.xml
     * @param suiteName suite name for framework init
     */
    public static void executeFromXml(String xmlPath, String suiteName) {
        FrameworkInitializer.initialise(suiteName);
        LoggerManager.info("RunTESTNG: loading suite from: " + xmlPath);

        TestNG testng = new TestNG();
        testng.setTestSuites(List.of(xmlPath));
        testng.run();

        FrameworkInitializer.shutdown();
    }

    /**
     * Main method entry point — enables {@code java -cp ... RunTESTNG} execution.
     *
     * <p>Expects system properties:</p>
     * <ul>
     *   <li>{@code -Dsuite.name=MySuite}</li>
     *   <li>{@code -Dtest.classes=com.project.tests.LoginTest,com.project.tests.CheckoutTest}</li>
     *   <li>{@code -Dexecution.mode=PARALLEL_METHODS} (optional)</li>
     *   <li>{@code -Dparallel.thread.count=5} (optional)</li>
     * </ul>
     */
    public static void main(String[] args) {
        String suiteName   = System.getProperty("suite.name", "NXG Suite");
        String classesArg  = System.getProperty("test.classes", "");

        if (classesArg.isBlank()) {
            LoggerManager.error("No test classes specified. Use -Dtest.classes=com.example.MyTest");
            System.exit(1);
        }

        String[] classes = classesArg.split(",");
        execute(suiteName, TestExecutionMode.SEQUENTIAL, 1, classes);
    }
}
