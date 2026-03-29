package com.project.reporting;

import com.project.core.ITestResultManager;
import com.project.utils.LoggerManager;
import io.qameta.allure.Allure;
import io.qameta.allure.AllureLifecycle;
import io.qameta.allure.model.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.UUID;

/**
 * Allure 2.x implementation of {@link ITestResultManager}.
 *
 * <p>Uses the Allure Java API to create structured test results that
 * the Allure CLI can render into an interactive HTML report.</p>
 *
 * <p>Results are written to the path configured by
 * {@code allure.results.path} in config.properties.</p>
 */
public class AllureResultManager implements ITestResultManager {

    private final AllureLifecycle lifecycle;

    /** ThreadLocal stores the current test UUID for parallel execution. */
    private static final ThreadLocal<String> CURRENT_TEST_UUID = new ThreadLocal<>();

    public AllureResultManager() {
        this.lifecycle = Allure.getLifecycle();
    }

    @Override
    public void initReport(String suiteName) {
        // Allure initialises automatically from allure.properties on classpath.
        // No explicit init needed here.
        LoggerManager.info("Allure result manager ready. Suite: " + suiteName);
    }

    @Override
    public void startTest(String testName, String testClass) {
        String uuid = UUID.randomUUID().toString();
        CURRENT_TEST_UUID.set(uuid);

        TestResult result = new TestResult()
            .setUuid(uuid)
            .setName(testName)
            .setFullName(testClass + "#" + testName)
            .setStatus(Status.PASSED);

        lifecycle.scheduleTestCase(result);
        lifecycle.startTestCase(uuid);
        LoggerManager.debug("Allure: started test case: " + testName);
    }

    @Override
    public void logPass(String message) {
        String uuid = CURRENT_TEST_UUID.get();
        if (uuid == null) return;
        lifecycle.updateTestCase(uuid, tc -> {
            tc.setStatus(Status.PASSED);
            tc.setStatusDetails(new StatusDetails().setMessage(message));
        });
        Allure.step(message, io.qameta.allure.model.Status.PASSED);
    }

    @Override
    public void logFail(String message, Throwable throwable) {
        String uuid = CURRENT_TEST_UUID.get();
        if (uuid == null) return;
        lifecycle.updateTestCase(uuid, tc -> {
            tc.setStatus(Status.FAILED);
            StatusDetails details = new StatusDetails().setMessage(message);
            if (throwable != null) {
                details.setTrace(buildStackTrace(throwable));
            }
            tc.setStatusDetails(details);
        });
    }

    @Override
    public void logSkip(String message) {
        String uuid = CURRENT_TEST_UUID.get();
        if (uuid == null) return;
        lifecycle.updateTestCase(uuid, tc -> {
            tc.setStatus(Status.SKIPPED);
            tc.setStatusDetails(new StatusDetails().setMessage(message));
        });
    }

    @Override
    public void logStep(String stepDescription) {
        Allure.step(stepDescription);
        LoggerManager.debug("Allure step: " + stepDescription);
    }

    @Override
    public void attachScreenshot(String screenshotPath, String title) {
        try {
            byte[] bytes = Files.readAllBytes(Paths.get(screenshotPath));
            Allure.addAttachment(title, "image/png", new ByteArrayInputStream(bytes), "png");
        } catch (IOException e) {
            LoggerManager.warn("Allure: failed to attach screenshot: " + screenshotPath);
        }
    }

    @Override
    public void attachText(String title, String content) {
        Allure.addAttachment(title, "text/plain",
            new ByteArrayInputStream(content.getBytes()), "txt");
    }

    @Override
    public void endTest() {
        String uuid = CURRENT_TEST_UUID.get();
        if (uuid == null) return;
        try {
            lifecycle.stopTestCase(uuid);
            lifecycle.writeTestCase(uuid);
        } catch (Exception e) {
            LoggerManager.warn("Allure: error ending test: " + e.getMessage());
        } finally {
            CURRENT_TEST_UUID.remove();
        }
    }

    @Override
    public void flushReport() {
        LoggerManager.info("Allure: results written. Run 'allure serve' to view.");
    }

    @Override
    public void addCategory(String category) {
        String uuid = CURRENT_TEST_UUID.get();
        if (uuid == null) return;
        lifecycle.updateTestCase(uuid, tc ->
            tc.getLabels().add(new Label().setName("suite").setValue(category))
        );
    }

    @Override
    public void setAuthor(String author) {
        String uuid = CURRENT_TEST_UUID.get();
        if (uuid == null) return;
        lifecycle.updateTestCase(uuid, tc ->
            tc.getLabels().add(new Label().setName("owner").setValue(author))
        );
    }

    // ------------------------------------------------------------------ //
    //  Private utilities
    // ------------------------------------------------------------------ //

    private String buildStackTrace(Throwable t) {
        StringBuilder sb = new StringBuilder();
        sb.append(t.toString()).append("\n");
        for (StackTraceElement ste : t.getStackTrace()) {
            sb.append("\tat ").append(ste.toString()).append("\n");
        }
        if (t.getCause() != null) {
            sb.append("Caused by: ").append(buildStackTrace(t.getCause()));
        }
        return sb.toString();
    }
}
