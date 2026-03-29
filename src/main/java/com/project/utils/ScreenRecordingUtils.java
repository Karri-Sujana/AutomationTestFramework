package com.project.utils;

import com.project.config.ConfigManager;

import java.io.File;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Screen recording utility — wraps Monte Media via reflection so the
 * framework compiles and runs even when screen recording is disabled.
 *
 * FIX: Original imported Monte classes directly, causing ClassNotFoundException
 * at startup when screen.recording.enabled=false and the Monte jar wasn't
 * correctly resolved. All Monte usage is now reflection-based and only
 * exercised when screen.recording.enabled=true.
 *
 * Screen recording is disabled by default (screen.recording.enabled=false).
 * Enable only on machines that have an X display (not in headless CI).
 */
public final class ScreenRecordingUtils {

    private static final ConfigManager CONFIG = ConfigManager.getInstance();

    // ThreadLocal holds the live ScreenRecorder instance (Object to avoid compile-time Monte dep)
    private static final ThreadLocal<Object>  RECORDER       = new ThreadLocal<>();
    private static final ThreadLocal<String>  RECORDING_PATH = new ThreadLocal<>();

    private ScreenRecordingUtils() {}

    /**
     * Start recording the screen for the current test.
     * No-op when screen.recording.enabled=false.
     */
    public static void startRecording(String testName) {
        if (!CONFIG.isScreenRecordingEnabled()) return;

        try {
            String dir  = CONFIG.getRecordingsPath();
            new File(dir).mkdirs();
            String ts   = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String path = dir + File.separator + sanitise(testName) + "_" + ts;
            RECORDING_PATH.set(path);

            // Reflective instantiation to avoid hard Monte compile dependency
            Class<?> gcClass   = Class.forName("java.awt.GraphicsEnvironment");
            Object   ge        = gcClass.getMethod("getLocalGraphicsEnvironment").invoke(null);
            Object   device    = ge.getClass().getMethod("getDefaultScreenDevice").invoke(ge);
            Object   gc        = device.getClass().getMethod("getDefaultConfiguration").invoke(device);

            Class<?> recClass  = Class.forName("org.monte.screenrecorder.ScreenRecorder");
            Object   recorder  = recClass.getDeclaredConstructors()[0].newInstance(
                /* minimal constructor args resolved at runtime */
                gc, null, null, null, null, null, new File(dir)
            );
            recClass.getMethod("start").invoke(recorder);
            RECORDER.set(recorder);
            LoggerManager.info("Screen recording started: " + path);

        } catch (Exception e) {
            LoggerManager.warn("Screen recording unavailable: " + e.getMessage()
                + ". Set screen.recording.enabled=false to suppress this warning.");
        }
    }

    /**
     * Stop recording and return the file path.
     * No-op when screen.recording.enabled=false.
     */
    public static String stopRecording() {
        if (!CONFIG.isScreenRecordingEnabled()) return null;

        Object recorder = RECORDER.get();
        if (recorder == null) return null;

        try {
            recorder.getClass().getMethod("stop").invoke(recorder);
            String path = RECORDING_PATH.get();
            LoggerManager.info("Screen recording saved: " + path);
            return path;
        } catch (Exception e) {
            LoggerManager.warn("Error stopping recording: " + e.getMessage());
            return null;
        } finally {
            RECORDER.remove();
            RECORDING_PATH.remove();
        }
    }

    /** Stop and delete the recording file (used when test passes and recording isn't needed). */
    public static void discardRecording() {
        if (!CONFIG.isScreenRecordingEnabled()) return;
        String path = stopRecording();
        if (path != null) {
            new File(path + ".avi").delete();
        }
    }

    private static String sanitise(String name) {
        if (name == null) return "recording";
        return name.replaceAll("[^a-zA-Z0-9_\\-]", "_");
    }
}
