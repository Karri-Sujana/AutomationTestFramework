package com.project.constants;

/**
 * Automation tool / driver strategy selection.
 * Extend when adding Appium, Playwright-bridge, or other drivers.
 */
public enum AutomationTool {
    SELENIUM,
    APPIUM,
    REST_ASSURED
}
