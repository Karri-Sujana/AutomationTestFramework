package com.project.core;

import com.project.utils.LoggerManager;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Selects a subset of discovered test methods based on runtime criteria.
 *
 * <p>Works with {@link TestMethodExtractor.TestMethodInfo} objects to
 * provide flexible include/exclude filtering for dynamic suite building.</p>
 */
public class TestMethodSelector {

    private List<TestMethodExtractor.TestMethodInfo> allMethods = new ArrayList<>();

    private final Set<String> includedGroups  = new LinkedHashSet<>();
    private final Set<String> excludedGroups  = new LinkedHashSet<>();
    private final Set<String> includedClasses = new LinkedHashSet<>();
    private final Set<String> excludedClasses = new LinkedHashSet<>();
    private final Set<String> includedMethods = new LinkedHashSet<>();
    private boolean enabledOnly = true;

    // ------------------------------------------------------------------ //
    //  Builder-style configuration
    // ------------------------------------------------------------------ //

    public TestMethodSelector from(List<TestMethodExtractor.TestMethodInfo> methods) {
        this.allMethods = new ArrayList<>(methods);
        return this;
    }

    public TestMethodSelector includeGroup(String group) {
        includedGroups.add(group);
        return this;
    }

    public TestMethodSelector excludeGroup(String group) {
        excludedGroups.add(group);
        return this;
    }

    public TestMethodSelector includeClass(String className) {
        includedClasses.add(className);
        return this;
    }

    public TestMethodSelector excludeClass(String className) {
        excludedClasses.add(className);
        return this;
    }

    public TestMethodSelector includeMethod(String methodName) {
        includedMethods.add(methodName);
        return this;
    }

    public TestMethodSelector includeDisabled() {
        this.enabledOnly = false;
        return this;
    }

    // ------------------------------------------------------------------ //
    //  Selection
    // ------------------------------------------------------------------ //

    /**
     * Apply all filters and return the selected test methods.
     *
     * @return filtered, sorted list of test method infos
     */
    public List<TestMethodExtractor.TestMethodInfo> select() {
        List<TestMethodExtractor.TestMethodInfo> result = allMethods.stream()
            .filter(m -> !enabledOnly || m.isEnabled())
            .filter(this::matchesGroupFilter)
            .filter(this::matchesClassFilter)
            .filter(this::matchesMethodFilter)
            .sorted(Comparator.comparingInt(TestMethodExtractor.TestMethodInfo::getPriority))
            .collect(Collectors.toList());

        LoggerManager.info("TestMethodSelector: selected " + result.size()
            + " / " + allMethods.size() + " methods");
        return result;
    }

    /**
     * Return the class names of all selected methods (deduped).
     */
    public List<String> selectClassNames() {
        return select().stream()
            .map(TestMethodExtractor.TestMethodInfo::getClassName)
            .distinct()
            .collect(Collectors.toList());
    }

    // ------------------------------------------------------------------ //
    //  Private filter predicates
    // ------------------------------------------------------------------ //

    private boolean matchesGroupFilter(TestMethodExtractor.TestMethodInfo m) {
        // Exclude wins over include
        List<String> methodGroups = Arrays.asList(m.getGroups());
        for (String ex : excludedGroups) {
            if (methodGroups.contains(ex)) return false;
        }
        if (includedGroups.isEmpty()) return true;
        for (String inc : includedGroups) {
            if (methodGroups.contains(inc)) return true;
        }
        return false;
    }

    private boolean matchesClassFilter(TestMethodExtractor.TestMethodInfo m) {
        if (excludedClasses.contains(m.getClassName())) return false;
        if (includedClasses.isEmpty()) return true;
        return includedClasses.contains(m.getClassName());
    }

    private boolean matchesMethodFilter(TestMethodExtractor.TestMethodInfo m) {
        if (includedMethods.isEmpty()) return true;
        return includedMethods.contains(m.getMethodName());
    }
}
