package com.project.listeners;

import com.project.utils.LoggerManager;
import com.project.utils.RetryAnalyzer;
import org.testng.IAnnotationTransformer;
import org.testng.annotations.ITestAnnotation;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * RetryListener — IAnnotationTransformer that auto-wires RetryAnalyzer
 * onto every @Test globally. No per-test annotation needed.
 * Retry count is read from config.properties: retry.count=2
 */
public class RetryListener implements IAnnotationTransformer {

    @Override
    public void transform(ITestAnnotation annotation,
                          Class testClass,
                          Constructor testConstructor,
                          Method testMethod) {
        if (annotation.getRetryAnalyzerClass() == null) {
            annotation.setRetryAnalyzer(RetryAnalyzer.class);
            LoggerManager.debug("[RetryListener] Wired RetryAnalyzer onto: "
                + (testMethod != null ? testMethod.getName() : "unknown"));
        }
    }
}
