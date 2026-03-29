package com.project.executor;

import com.project.core.TestMethodExtractor;
import com.project.utils.LoggerManager;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Executor-layer test method selector.
 *
 * <p>Extends the core {@link com.project.core.TestMethodSelector} with
 * convenience factory methods suited to CLI/CI-driven execution.</p>
 *
 * <p>Usage:</p>
 * <pre>
 *   List&lt;String&gt; classes = new TestMethodSelector()
 *       .fromPackage("com.project.tests")
 *       .withGroup("smoke")
 *       .selectClassNames();
 * </pre>
 */
public class TestMethodSelector {

    private final TestNGMethodExtractor extractor = new TestNGMethodExtractor();
    private final com.project.core.TestMethodSelector coreSelector =
        new com.project.core.TestMethodSelector();

    private List<TestMethodExtractor.TestMethodInfo> discoveredMethods;

    // ------------------------------------------------------------------ //
    //  Discovery entry points
    // ------------------------------------------------------------------ //

    /**
     * Discover test methods from a base package and load them for selection.
     */
    public TestMethodSelector fromPackage(String basePackage) {
        discoveredMethods = extractor.discoverAndExtract(basePackage);
        coreSelector.from(discoveredMethods);
        return this;
    }

    /**
     * Load from an explicit list of class names.
     */
    public TestMethodSelector fromClasses(List<String> classNames) {
        discoveredMethods = extractor.extractMethods(classNames);
        coreSelector.from(discoveredMethods);
        return this;
    }

    // ------------------------------------------------------------------ //
    //  Filter API (mirrors core selector)
    // ------------------------------------------------------------------ //

    public TestMethodSelector withGroup(String group) {
        coreSelector.includeGroup(group);
        return this;
    }

    public TestMethodSelector excludeGroup(String group) {
        coreSelector.excludeGroup(group);
        return this;
    }

    public TestMethodSelector withClass(String className) {
        coreSelector.includeClass(className);
        return this;
    }

    public TestMethodSelector withMethod(String methodName) {
        coreSelector.includeMethod(methodName);
        return this;
    }

    public TestMethodSelector includeDisabled() {
        coreSelector.includeDisabled();
        return this;
    }

    // ------------------------------------------------------------------ //
    //  Selection outputs
    // ------------------------------------------------------------------ //

    /**
     * Return selected test methods.
     */
    public List<TestMethodExtractor.TestMethodInfo> selectMethods() {
        return coreSelector.select();
    }

    /**
     * Return deduplicated class names of all selected test methods.
     * Ready to pass directly to {@link com.project.engine.ExecutionEngine#addTestClasses}.
     */
    public List<String> selectClassNames() {
        List<String> names = coreSelector.selectClassNames();
        LoggerManager.info("TestMethodSelector: selected " + names.size() + " class(es)");
        return names;
    }

    /**
     * Print a human-readable summary of the selection to the log.
     */
    public void logSummary() {
        List<TestMethodExtractor.TestMethodInfo> selected = selectMethods();
        LoggerManager.info("═══ Test Selection Summary ═══");
        selected.forEach(m -> LoggerManager.info(
            "  " + m.getClassName() + "#" + m.getMethodName()
                + " [priority=" + m.getPriority() + "]"
        ));
        LoggerManager.info("Total: " + selected.size() + " method(s)");
    }
}
