package com.project.core;

import com.project.utils.LoggerManager;
import org.testng.annotations.Test;

import java.lang.reflect.Method;
import java.util.*;

/**
 * Extracts TestNG test method metadata from class reflection.
 *
 * <p>Used by the executor layer to build dynamic TestNG suites without
 * requiring a pre-written testng.xml file. Supports filtering by groups,
 * class names, and method name patterns.</p>
 */
public class TestMethodExtractor {

    /**
     * Represents metadata about a discovered test method.
     */
    public static class TestMethodInfo {
        private final String className;
        private final String methodName;
        private final String[] groups;
        private final String description;
        private final boolean enabled;
        private final int priority;

        public TestMethodInfo(String className, String methodName,
                              String[] groups, String description,
                              boolean enabled, int priority) {
            this.className   = className;
            this.methodName  = methodName;
            this.groups      = groups;
            this.description = description;
            this.enabled     = enabled;
            this.priority    = priority;
        }

        public String getClassName()   { return className;   }
        public String getMethodName()  { return methodName;  }
        public String[] getGroups()    { return groups;       }
        public String getDescription() { return description; }
        public boolean isEnabled()     { return enabled;      }
        public int getPriority()       { return priority;     }

        @Override
        public String toString() {
            return className + "#" + methodName + " groups=" + Arrays.toString(groups);
        }
    }

    // ------------------------------------------------------------------ //
    //  Public API
    // ------------------------------------------------------------------ //

    /**
     * Extract all @Test methods from the given classes.
     *
     * @param classes list of fully-qualified class names
     * @return list of TestMethodInfo, sorted by priority
     */
    public List<TestMethodInfo> extractFromClasses(List<String> classes) {
        List<TestMethodInfo> result = new ArrayList<>();
        for (String className : classes) {
            try {
                Class<?> clazz = Class.forName(className);
                result.addAll(extractFromClass(clazz));
            } catch (ClassNotFoundException e) {
                LoggerManager.error("Class not found during test extraction: " + className);
            }
        }
        result.sort(Comparator.comparingInt(TestMethodInfo::getPriority));
        return result;
    }

    /**
     * Extract @Test methods from a single class.
     */
    public List<TestMethodInfo> extractFromClass(Class<?> clazz) {
        List<TestMethodInfo> result = new ArrayList<>();
        for (Method method : clazz.getMethods()) {
            Test annotation = method.getAnnotation(Test.class);
            if (annotation != null) {
                result.add(new TestMethodInfo(
                    clazz.getName(),
                    method.getName(),
                    annotation.groups(),
                    annotation.description(),
                    annotation.enabled(),
                    annotation.priority()
                ));
            }
        }
        return result;
    }

    /**
     * Filter methods by group membership.
     */
    public List<TestMethodInfo> filterByGroup(List<TestMethodInfo> methods, String group) {
        List<TestMethodInfo> filtered = new ArrayList<>();
        for (TestMethodInfo info : methods) {
            for (String g : info.getGroups()) {
                if (g.equalsIgnoreCase(group)) {
                    filtered.add(info);
                    break;
                }
            }
        }
        return filtered;
    }

    /**
     * Filter methods whose name matches a simple glob pattern (* = wildcard).
     */
    public List<TestMethodInfo> filterByNamePattern(List<TestMethodInfo> methods, String pattern) {
        String regex = pattern.replace(".", "\\.").replace("*", ".*");
        List<TestMethodInfo> filtered = new ArrayList<>();
        for (TestMethodInfo info : methods) {
            if (info.getMethodName().matches(regex)) {
                filtered.add(info);
            }
        }
        return filtered;
    }
}
