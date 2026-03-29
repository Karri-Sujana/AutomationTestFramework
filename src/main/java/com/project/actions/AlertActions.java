package com.project.actions;

import com.project.ai.SmartWaitEngine;
import com.project.driver.DriverManager;
import com.project.utils.LoggerManager;
import org.openqa.selenium.Alert;
import org.openqa.selenium.NoAlertPresentException;

/**
 * AlertActions — Part 12: complete alert/dialog utility.
 *
 * All methods include:
 *   - ExplicitWait (SmartWaitEngine.waitForAlert)
 *   - Logging
 *   - Exception handling with descriptive messages
 */
public class AlertActions {

    private final SmartWaitEngine waiter;

    public AlertActions() {
        this.waiter = new SmartWaitEngine();
    }

    // ------------------------------------------------------------------ //
    //  Core alert operations
    // ------------------------------------------------------------------ //

    /** Wait for an alert and accept it. Returns the alert text. */
    public String acceptAlert() {
        LoggerManager.step("[AlertActions] acceptAlert");
        try {
            Alert alert = waiter.waitForAlert();
            String text = alert.getText();
            alert.accept();
            LoggerManager.info("[AlertActions] Alert accepted. Text: '" + text + "'");
            return text;
        } catch (NoAlertPresentException e) {
            throw new RuntimeException("[AlertActions] No alert present to accept", e);
        } catch (Exception e) {
            throw new RuntimeException("[AlertActions] acceptAlert failed: " + e.getMessage(), e);
        }
    }

    /** Wait for an alert and dismiss it. Returns the alert text. */
    public String dismissAlert() {
        LoggerManager.step("[AlertActions] dismissAlert");
        try {
            Alert alert = waiter.waitForAlert();
            String text = alert.getText();
            alert.dismiss();
            LoggerManager.info("[AlertActions] Alert dismissed. Text: '" + text + "'");
            return text;
        } catch (NoAlertPresentException e) {
            throw new RuntimeException("[AlertActions] No alert present to dismiss", e);
        } catch (Exception e) {
            throw new RuntimeException("[AlertActions] dismissAlert failed: " + e.getMessage(), e);
        }
    }

    /** Wait for and return alert text WITHOUT closing it. */
    public String getAlertText() {
        LoggerManager.step("[AlertActions] getAlertText");
        try {
            Alert alert = waiter.waitForAlert();
            String text = alert.getText();
            LoggerManager.info("[AlertActions] Alert text: '" + text + "'");
            return text;
        } catch (Exception e) {
            throw new RuntimeException("[AlertActions] getAlertText failed: " + e.getMessage(), e);
        }
    }

    /** Send text to a prompt dialog, then accept it. */
    public void sendTextToAlert(String text) {
        LoggerManager.step("[AlertActions] sendTextToAlert: '" + text + "'");
        try {
            Alert alert = waiter.waitForAlert();
            alert.sendKeys(text);
            alert.accept();
            LoggerManager.info("[AlertActions] Sent '" + text + "' to prompt and accepted");
        } catch (Exception e) {
            throw new RuntimeException("[AlertActions] sendTextToAlert failed: " + e.getMessage(), e);
        }
    }

    /** Wait until alert is present. Returns the Alert reference. */
    public Alert waitForAlert() {
        LoggerManager.step("[AlertActions] waitForAlert");
        try {
            return waiter.waitForAlert();
        } catch (Exception e) {
            throw new RuntimeException("[AlertActions] waitForAlert timed out: " + e.getMessage(), e);
        }
    }

    /** Returns true if an alert is currently present (non-blocking). */
    public boolean isAlertPresent() {
        try {
            DriverManager.getDriver().switchTo().alert();
            return true;
        } catch (NoAlertPresentException e) {
            return false;
        }
    }

    /** Accept alert if present — silently no-op if no alert. */
    public void acceptAlertIfPresent() {
        if (isAlertPresent()) {
            acceptAlert();
        } else {
            LoggerManager.debug("[AlertActions] No alert present — skipping acceptAlertIfPresent");
        }
    }
}
