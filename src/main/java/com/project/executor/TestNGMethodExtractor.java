package com.project.executor;

import com.project.core.TestMethodExtractor;
import com.project.utils.LoggerManager;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.List;

/**
 * Executor-layer wrapper around {@link TestMethodExtractor} that adds
 * classpath scanning capabilities for dynamic test discovery.
 *
 * <p>Scans compiled class files under a given base package to discover
 * all {@code @Test}-annotated methods without needing an explicit class list.</p>
 */
public class TestNGMethodExtractor {

    private final TestMethodExtractor coreExtractor = new TestMethodExtractor();

    // ------------------------------------------------------------------ //
    //  Discovery
    // ------------------------------------------------------------------ //

    /**
     * Discover all test classes under the given base package using
     * the context class loader.
     *
     * @param basePackage e.g. "com.project.tests"
     * @return list of fully-qualified class names that contain @Test methods
     */
    public List<String> discoverTestClasses(String basePackage) {
        List<String> testClasses = new ArrayList<>();
        String path = basePackage.replace('.', '/');

        try {
            ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
            URL resource = classLoader.getResource(path);
            if (resource == null) {
                LoggerManager.warn("TestNGMethodExtractor: package not found: " + basePackage);
                return testClasses;
            }

            File packageDir = new File(resource.getFile());
            if (!packageDir.exists()) {
                LoggerManager.warn("TestNGMethodExtractor: directory not found: " + packageDir);
                return testClasses;
            }

            scanDirectory(packageDir, basePackage, testClasses);

        } catch (Exception e) {
            LoggerManager.error("Error discovering test classes: " + e.getMessage(), e);
        }

        LoggerManager.info("TestNGMethodExtractor: discovered " + testClasses.size()
            + " test class(es) in package: " + basePackage);
        return testClasses;
    }

    /**
     * Extract {@link TestMethodExtractor.TestMethodInfo} objects from a list
     * of fully-qualified class names.
     */
    public List<TestMethodExtractor.TestMethodInfo> extractMethods(List<String> classNames) {
        return coreExtractor.extractFromClasses(classNames);
    }

    /**
     * Discover and extract in one call.
     */
    public List<TestMethodExtractor.TestMethodInfo> discoverAndExtract(String basePackage) {
        List<String> classes = discoverTestClasses(basePackage);
        return extractMethods(classes);
    }

    // ------------------------------------------------------------------ //
    //  Private
    // ------------------------------------------------------------------ //

    private void scanDirectory(File dir, String packageName, List<String> result) {
        File[] files = dir.listFiles();
        if (files == null) return;

        for (File file : files) {
            if (file.isDirectory()) {
                scanDirectory(file, packageName + "." + file.getName(), result);
            } else if (file.getName().endsWith(".class")
                    && !file.getName().contains("$")) {  // skip inner/anonymous classes
                String className = packageName + "."
                    + file.getName().replace(".class", "");
                try {
                    Class<?> clazz = Class.forName(className);
                    if (!coreExtractor.extractFromClass(clazz).isEmpty()) {
                        result.add(className);
                        LoggerManager.debug("Discovered test class: " + className);
                    }
                } catch (ClassNotFoundException | NoClassDefFoundError e) {
                    LoggerManager.debug("Skipping class (not loadable): " + className);
                }
            }
        }
    }
}
