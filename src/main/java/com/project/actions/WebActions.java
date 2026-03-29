package com.project.actions;

import com.project.ai.FailureAnalyzer;
import com.project.ai.SelfHealingManager;
import com.project.ai.SmartWaitEngine;
import com.project.driver.DriverManager;
import com.project.utils.LoggerManager;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.Select;

import java.util.ArrayList;
import java.util.List;

/**
 * Public action API consumed by all Component classes.
 *
 * AI Execution Pipeline (every action):
 *   WebActions
 *     -> SmartWaitEngine    (condition-based waits, zero Thread.sleep)
 *     -> SelfHealingManager (auto-recovers stale/broken locators)
 *     -> Selenium action    (actual browser interaction)
 *     -> FailureAnalyzer    (on exception: categorise + log diagnostics)
 *
 * Architecture Rule:
 *   Components call WebActions.
 *   PageObjects never import WebActions — they only expose WebElements.
 */
public class WebActions {

    private final SmartWaitEngine    waitEngine;
    private final SelfHealingManager healingManager;
    private final FailureAnalyzer    failureAnalyzer;

    public WebActions() {
        this.waitEngine      = new SmartWaitEngine();
        this.healingManager  = new SelfHealingManager();
        this.failureAnalyzer = new FailureAnalyzer();
    }

    // ---- Click --------------------------------------------------------

    public void click(WebElement element) {
        LoggerManager.step("Click: " + describe(element));
        try {
            waitEngine.waitForClickable(element);
            element.click();
        } catch (org.openqa.selenium.ElementClickInterceptedException intercepted) {
            LoggerManager.warn("Click intercepted — retrying via JS");
            jsClick(element);
        } catch (Exception e) {
            FailureAnalyzer.FailureReport r = failureAnalyzer.analyse("click", e, safeDriver());
            LoggerManager.error("click failed [" + r.getCategory() + "]: " + r.getSuggestion());
            throw new RuntimeException("WebActions.click failed on: " + describe(element), e);
        }
    }

    public void doubleClick(WebElement element) {
        LoggerManager.step("DoubleClick: " + describe(element));
        try {
            waitEngine.waitForClickable(element);
            new Actions(DriverManager.getDriver()).doubleClick(element).perform();
        } catch (Exception e) {
            FailureAnalyzer.FailureReport r = failureAnalyzer.analyse("doubleClick", e, safeDriver());
            LoggerManager.error("doubleClick failed [" + r.getCategory() + "]");
            throw new RuntimeException("WebActions.doubleClick failed", e);
        }
    }

    public void rightClick(WebElement element) {
        try {
            waitEngine.waitForVisible(element);
            new Actions(DriverManager.getDriver()).contextClick(element).perform();
        } catch (Exception e) {
            throw new RuntimeException("WebActions.rightClick failed", e);
        }
    }

    public void clickIfVisible(WebElement element) {
        try {
            if (isDisplayed(element)) click(element);
        } catch (Exception ignored) { }
    }

    public void clickWithOffset(WebElement element, int x, int y) {
        try {
            waitEngine.waitForClickable(element);
            new Actions(DriverManager.getDriver()).moveToElement(element, x, y).click().perform();
        } catch (Exception e) {
            throw new RuntimeException("WebActions.clickWithOffset failed", e);
        }
    }

    // ---- Input --------------------------------------------------------

    public void inputText(WebElement element, String text) {
        LoggerManager.step("InputText '" + text + "'");
        try {
            waitEngine.waitForVisible(element);
            element.sendKeys(text);
        } catch (Exception e) {
            FailureAnalyzer.FailureReport r = failureAnalyzer.analyse("inputText", e, safeDriver());
            LoggerManager.error("inputText failed [" + r.getCategory() + "]: " + r.getSuggestion());
            throw new RuntimeException("WebActions.inputText failed", e);
        }
    }

    public void clearAndInputText(WebElement element, String text) {
        LoggerManager.step("ClearAndInput '" + text + "'");
        try {
            waitEngine.waitForVisible(element);
            element.clear();
            element.sendKeys(text);
        } catch (Exception e) {
            FailureAnalyzer.FailureReport r = failureAnalyzer.analyse("clearAndInputText", e, safeDriver());
            LoggerManager.error("clearAndInputText failed [" + r.getCategory() + "]");
            throw new RuntimeException("WebActions.clearAndInputText failed", e);
        }
    }

    public void appendText(WebElement element, String text) {
        try { waitEngine.waitForVisible(element); element.sendKeys(text); }
        catch (Exception e) { throw new RuntimeException("appendText failed", e); }
    }

    public void pressEnter(WebElement element) {
        try { element.sendKeys(Keys.ENTER); }
        catch (Exception e) { throw new RuntimeException("pressEnter failed", e); }
    }

    public void pressTab(WebElement element) {
        try { element.sendKeys(Keys.TAB); }
        catch (Exception e) { throw new RuntimeException("pressTab failed", e); }
    }

    public void pressKey(WebElement element, CharSequence... keys) {
        try { element.sendKeys(keys); }
        catch (Exception e) { throw new RuntimeException("pressKey failed", e); }
    }

    // ---- Dropdown -----------------------------------------------------

    public void selectByVisibleText(WebElement element, String text) {
        LoggerManager.step("Select '" + text + "'");
        try {
            waitEngine.waitForVisible(element);
            new Select(element).selectByVisibleText(text);
        } catch (Exception e) {
            FailureAnalyzer.FailureReport r = failureAnalyzer.analyse("selectByVisibleText", e, safeDriver());
            LoggerManager.error("selectByVisibleText failed [" + r.getCategory() + "]");
            throw new RuntimeException("selectByVisibleText failed for: " + text, e);
        }
    }

    public void selectByValue(WebElement element, String value) {
        try { waitEngine.waitForVisible(element); new Select(element).selectByValue(value); }
        catch (Exception e) { throw new RuntimeException("selectByValue failed: " + value, e); }
    }

    public void selectByIndex(WebElement element, int index) {
        try { waitEngine.waitForVisible(element); new Select(element).selectByIndex(index); }
        catch (Exception e) { throw new RuntimeException("selectByIndex failed: " + index, e); }
    }

    public String getSelectedOption(WebElement element) {
        try { return new Select(element).getFirstSelectedOption().getText(); }
        catch (Exception e) { throw new RuntimeException("getSelectedOption failed", e); }
    }

    public List<String> getAllOptions(WebElement element) {
        try {
            List<String> opts = new ArrayList<>();
            new Select(element).getOptions().forEach(o -> opts.add(o.getText()));
            return opts;
        } catch (Exception e) { throw new RuntimeException("getAllOptions failed", e); }
    }

    // ---- State queries ------------------------------------------------

    public boolean isDisplayed(WebElement element) {
        try { return element.isDisplayed(); } catch (Exception e) { return false; }
    }

    public boolean isEnabled(WebElement element) {
        try { return element.isEnabled(); } catch (Exception e) { return false; }
    }

    public boolean isSelected(WebElement element) {
        try { return element.isSelected(); } catch (Exception e) { return false; }
    }

    public String getText(WebElement element) {
        try {
            waitEngine.waitForVisible(element);
            String t = element.getText();
            if (t == null || t.isBlank()) t = element.getAttribute("innerText");
            return t != null ? t.trim() : "";
        } catch (Exception e) { throw new RuntimeException("getText failed", e); }
    }

    public String getAttribute(WebElement element, String attribute) {
        try { return element.getAttribute(attribute); }
        catch (Exception e) { throw new RuntimeException("getAttribute failed: " + attribute, e); }
    }

    public String getCssValue(WebElement element, String property) {
        try { return element.getCssValue(property); }
        catch (Exception e) { throw new RuntimeException("getCssValue failed: " + property, e); }
    }

    // ---- Explicit waits -----------------------------------------------

    public WebElement waitUntilVisible(WebElement element)   { return waitEngine.waitForVisible(element);  }
    public WebElement waitUntilClickable(WebElement element) { return waitEngine.waitForClickable(element);}
    public boolean waitUntilInvisible(WebElement element)    { return waitEngine.waitForInvisible(element);}
    public boolean waitForText(WebElement element, String t) { return waitEngine.waitForText(element, t);  }

    // ---- Mouse --------------------------------------------------------

    public void hoverOver(WebElement element) {
        try { waitEngine.waitForVisible(element); new Actions(DriverManager.getDriver()).moveToElement(element).perform(); }
        catch (Exception e) { throw new RuntimeException("hoverOver failed", e); }
    }

    public void dragAndDrop(WebElement source, WebElement target) {
        try { new Actions(DriverManager.getDriver()).dragAndDrop(source, target).perform(); }
        catch (Exception e) { throw new RuntimeException("dragAndDrop failed", e); }
    }

    public void scrollIntoView(WebElement element) {
        try { ((JavascriptExecutor) DriverManager.getDriver())
                .executeScript("arguments[0].scrollIntoView({behavior:'smooth',block:'center'});", element); }
        catch (Exception e) { LoggerManager.warn("scrollIntoView failed: " + e.getMessage()); }
    }

    // ---- JavaScript ---------------------------------------------------

    public void jsClick(WebElement element) {
        try { ((JavascriptExecutor) DriverManager.getDriver()).executeScript("arguments[0].click();", element); }
        catch (Exception e) { throw new RuntimeException("jsClick failed", e); }
    }

    public Object executeScript(String script, Object... args) {
        return ((JavascriptExecutor) DriverManager.getDriver()).executeScript(script, args);
    }

    // ---- File upload --------------------------------------------------

    public void uploadFile(WebElement element, String absoluteFilePath) {
        LoggerManager.step("UploadFile: " + absoluteFilePath);
        try { element.sendKeys(absoluteFilePath); }
        catch (Exception e) { throw new RuntimeException("uploadFile failed: " + absoluteFilePath, e); }
    }

    // ---- SelfHealing --------------------------------------------------

    /** Find element using SelfHealingManager — use for brittle locators. */
    public WebElement findWithHealing(By locator) {
        return healingManager.findWithHealing(locator);
    }

    // ---- Utility ------------------------------------------------------

    public boolean elementExists(WebElement element) {
        try { return element != null && element.isDisplayed(); } catch (Exception e) { return false; }
    }

    public int getElementCount(List<WebElement> elements) {
        return elements != null ? elements.size() : 0;
    }

    // ---- Private helpers ----------------------------------------------

    private String describe(WebElement element) {
        try {
            String tag = element.getTagName();
            String id  = element.getAttribute("id");
            return "<" + tag + (id != null && !id.isBlank() ? " id='" + id + "'" : "") + ">";
        } catch (Exception e) { return "[element]"; }
    }

    private WebDriver safeDriver() {
        try { return DriverManager.getDriver(); } catch (Exception e) { return null; }
    }
}
