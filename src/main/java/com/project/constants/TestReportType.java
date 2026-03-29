package com.project.constants;

/**
 * Report generation strategy. ReportManager uses this to
 * instantiate the correct ITestResultManager implementation.
 */
public enum TestReportType {
    ALLURE,
    EXTENT,
    BOTH,
    NONE
}
