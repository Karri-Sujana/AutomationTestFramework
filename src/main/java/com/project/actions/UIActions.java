package com.project.actions;

import com.project.ai.FailureAnalyzer;
import com.project.ai.SmartWaitEngine;
import com.project.driver.DriverManager;
import com.project.utils.LoggerManager;
import com.project.utils.ScreenshotUtils;
import org.openqa.selenium.*;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.Select;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * UIActions — complete UI action library.
 *
 * Every method:
 *   1. Logs via LoggerManager
 *   2. Waits via SmartWaitEngine (explicit waits — zero Thread.sleep)
 *   3. Performs the Selenium/Actions API call
 *   4. On failure: screenshot + FailureAnalyzer + rethrows
 *
 * Covers:
 *   Click family        : click, doubleClick, rightClick, clickAndHold, release,
 *                         clickWithOffset, clickIfVisible, jsClick
 *   Input               : type, clear, clearAndType, appendText, pressEnter,
 *                         pressTab, pressKey, uploadFile
 *   Keyboard (Actions)  : keyDown, keyUp, sendKeys (Actions chain)
 *   Mouse (Actions)     : hover / moveToElement, moveToElementWithOffset,
 *                         moveByOffset, dragAndDrop, dragAndDropByOffset
 *   Scroll              : scrollIntoView, scrollByPixels, scrollToTop, scrollToBottom
 *   Dropdown / Select   : selectByVisibleText, selectByValue, selectByIndex,
 *                         getSelectedOption, getAllOptions, deselectAll
 *   State queries       : isDisplayed, isEnabled, isSelected, getText,
 *                         getAttribute, getCssValue, getTagName, getSize,
 *                         getLocation, getElementCount
 *   Wait helpers        : waitForVisible, waitForClickable, waitForInvisible,
 *                         waitForText, waitForAttributeValue
 *   Frame / Window      : switchToFrame (index/name/element), switchToDefaultContent,
 *                         switchToWindow, switchToNewWindow, closeCurrentWindow,
 *                         getAllWindowHandles, getCurrentWindowHandle
 *   JavaScript          : jsClick, jsScrollIntoView, executeScript
 *   Misc                : pause (Actions), highlightElement
 */
public class UIActions {

    private final SmartWaitEngine waiter;
    private final FailureAnalyzer analyzer;

    public UIActions() {
        this.waiter   = new SmartWaitEngine();
        this.analyzer = new FailureAnalyzer();
    }

    // ================================================================== //
    //  CLICK FAMILY
    // ================================================================== //

    public void click(WebElement element) {
        log("click");
        try {
            waiter.waitForClickable(element);
            element.click();
        } catch (ElementClickInterceptedException e) {
            log("click intercepted — JS fallback");
            jsClick(element);
        } catch (Exception e) {
            fail("click", element, e);
        }
    }

    public void doubleClick(WebElement element) {
        log("doubleClick");
        try {
            waiter.waitForClickable(element);
            new Actions(driver()).doubleClick(element).perform();
        } catch (Exception e) { fail("doubleClick", element, e); }
    }

    public void rightClick(WebElement element) {
        log("rightClick (contextClick)");
        try {
            waiter.waitForVisible(element);
            new Actions(driver()).contextClick(element).perform();
        } catch (Exception e) { fail("rightClick", element, e); }
    }

    /** Click and hold without releasing — use release() to finish. */
    public void clickAndHold(WebElement element) {
        log("clickAndHold");
        try {
            waiter.waitForClickable(element);
            new Actions(driver()).clickAndHold(element).perform();
        } catch (Exception e) { fail("clickAndHold", element, e); }
    }

    /** Release a held click on an element. */
    public void release(WebElement element) {
        log("release");
        try {
            new Actions(driver()).release(element).perform();
        } catch (Exception e) { fail("release", element, e); }
    }

    /** Release at current mouse position. */
    public void release() {
        log("release (at current position)");
        try {
            new Actions(driver()).release().perform();
        } catch (Exception e) { fail("release", null, e); }
    }

    /** Click at a pixel offset from the element's centre. */
    public void clickWithOffset(WebElement element, int xOffset, int yOffset) {
        log("clickWithOffset (" + xOffset + "," + yOffset + ")");
        try {
            waiter.waitForClickable(element);
            new Actions(driver()).moveToElement(element, xOffset, yOffset).click().perform();
        } catch (Exception e) { fail("clickWithOffset", element, e); }
    }

    public void clickIfVisible(WebElement element) {
        if (isDisplayed(element)) click(element);
        else log("clickIfVisible — not visible, skipped");
    }

    // ================================================================== //
    //  INPUT
    // ================================================================== //

    public void type(WebElement element, String text) {
        log("type: '" + text + "'");
        try {
            waiter.waitForVisible(element);
            element.sendKeys(text);
        } catch (Exception e) { fail("type", element, e); }
    }

    public void clear(WebElement element) {
        log("clear");
        try {
            waiter.waitForVisible(element);
            element.clear();
        } catch (Exception e) { fail("clear", element, e); }
    }

    public void clearAndType(WebElement element, String text) {
        clear(element);
        type(element, text);
    }

    public void appendText(WebElement element, String text) {
        log("appendText: '" + text + "'");
        try {
            waiter.waitForVisible(element);
            element.sendKeys(text);
        } catch (Exception e) { fail("appendText", element, e); }
    }

    public void pressEnter(WebElement element) {
        log("pressEnter");
        try { element.sendKeys(Keys.ENTER); }
        catch (Exception e) { fail("pressEnter", element, e); }
    }

    public void pressTab(WebElement element) {
        log("pressTab");
        try { element.sendKeys(Keys.TAB); }
        catch (Exception e) { fail("pressTab", element, e); }
    }

    public void pressKey(WebElement element, CharSequence... keys) {
        log("pressKey: " + List.of(keys));
        try { element.sendKeys(keys); }
        catch (Exception e) { fail("pressKey", element, e); }
    }

    public void uploadFile(WebElement element, String absoluteFilePath) {
        log("uploadFile: " + absoluteFilePath);
        try { element.sendKeys(absoluteFilePath); }
        catch (Exception e) { fail("uploadFile", element, e); }
    }

    // ================================================================== //
    //  KEYBOARD ACTIONS  (Actions API)
    // ================================================================== //

    /**
     * Hold a modifier key down (e.g. Keys.SHIFT, Keys.CONTROL, Keys.ALT).
     * Call keyUp() after to release.
     */
    public void keyDown(Keys key) {
        log("keyDown: " + key);
        try {
            new Actions(driver()).keyDown(key).perform();
        } catch (Exception e) { fail("keyDown", null, e); }
    }

    public void keyDown(WebElement element, Keys key) {
        log("keyDown on element: " + key);
        try {
            new Actions(driver()).keyDown(element, key).perform();
        } catch (Exception e) { fail("keyDown(element)", element, e); }
    }

    public void keyUp(Keys key) {
        log("keyUp: " + key);
        try {
            new Actions(driver()).keyUp(key).perform();
        } catch (Exception e) { fail("keyUp", null, e); }
    }

    public void keyUp(WebElement element, Keys key) {
        log("keyUp on element: " + key);
        try {
            new Actions(driver()).keyUp(element, key).perform();
        } catch (Exception e) { fail("keyUp(element)", element, e); }
    }

    /** Send keys via the Actions API (bypasses element focus — useful for keyboard shortcuts). */
    public void sendKeysViaActions(CharSequence... keys) {
        log("sendKeysViaActions");
        try {
            new Actions(driver()).sendKeys(keys).perform();
        } catch (Exception e) { fail("sendKeysViaActions", null, e); }
    }

    /** CTRL+A to select all, CTRL+C to copy, etc. */
    public void keyboardShortcut(Keys modifier, String key) {
        log("keyboardShortcut: " + modifier + "+" + key);
        try {
            new Actions(driver()).keyDown(modifier).sendKeys(key).keyUp(modifier).perform();
        } catch (Exception e) { fail("keyboardShortcut", null, e); }
    }

    // ================================================================== //
    //  MOUSE / HOVER / MOVE  (Actions API)
    // ================================================================== //

    /** Move mouse to element centre (triggers CSS :hover). */
    public void hover(WebElement element) {
        log("hover / moveToElement");
        try {
            waiter.waitForVisible(element);
            new Actions(driver()).moveToElement(element).perform();
        } catch (Exception e) { fail("hover", element, e); }
    }

    /** Move mouse to element centre — alias for hover(). */
    public void moveToElement(WebElement element) {
        hover(element);
    }

    /** Move mouse to an offset FROM the element centre. */
    public void moveToElementWithOffset(WebElement element, int xOffset, int yOffset) {
        log("moveToElement with offset (" + xOffset + "," + yOffset + ")");
        try {
            waiter.waitForVisible(element);
            new Actions(driver()).moveToElement(element, xOffset, yOffset).perform();
        } catch (Exception e) { fail("moveToElementWithOffset", element, e); }
    }

    /** Move mouse by pixel offset from its CURRENT position. */
    public void moveByOffset(int xOffset, int yOffset) {
        log("moveByOffset (" + xOffset + "," + yOffset + ")");
        try {
            new Actions(driver()).moveByOffset(xOffset, yOffset).perform();
        } catch (Exception e) { fail("moveByOffset", null, e); }
    }

    // ================================================================== //
    //  DRAG AND DROP  (Actions API)
    // ================================================================== //

    /** Drag source element and drop it onto target element. */
    public void dragAndDrop(WebElement source, WebElement target) {
        log("dragAndDrop");
        try {
            waiter.waitForVisible(source);
            waiter.waitForVisible(target);
            new Actions(driver()).dragAndDrop(source, target).perform();
        } catch (Exception e) { fail("dragAndDrop", source, e); }
    }

    /** Drag source by pixel offset from its current position. */
    public void dragAndDropByOffset(WebElement source, int xOffset, int yOffset) {
        log("dragAndDropByOffset (" + xOffset + "," + yOffset + ")");
        try {
            waiter.waitForVisible(source);
            new Actions(driver()).dragAndDropBy(source, xOffset, yOffset).perform();
        } catch (Exception e) { fail("dragAndDropByOffset", source, e); }
    }

    /**
     * Drag using clickAndHold → moveToElement → release.
     * Use when standard dragAndDrop is not working (common with HTML5 drag).
     */
    public void dragAndDropManual(WebElement source, WebElement target) {
        log("dragAndDropManual (clickAndHold → moveToElement → release)");
        try {
            waiter.waitForVisible(source);
            waiter.waitForVisible(target);
            new Actions(driver())
                .clickAndHold(source)
                .pause(Duration.ofMillis(500))
                .moveToElement(target)
                .pause(Duration.ofMillis(500))
                .release(target)
                .perform();
        } catch (Exception e) { fail("dragAndDropManual", source, e); }
    }

    // ================================================================== //
    //  SCROLL
    // ================================================================== //

    public void scrollIntoView(WebElement element) {
        log("scrollIntoView");
        try {
            executeScript("arguments[0].scrollIntoView({behavior:'smooth',block:'center'});", element);
        } catch (Exception e) {
            LoggerManager.warn("[UIActions] scrollIntoView failed: " + e.getMessage());
        }
    }

    /** Scroll the page by pixel offsets from current position. */
    public void scrollByPixels(int xPixels, int yPixels) {
        log("scrollByPixels (" + xPixels + "," + yPixels + ")");
        executeScript("window.scrollBy(arguments[0], arguments[1]);", xPixels, yPixels);
    }

    public void scrollToTop() {
        log("scrollToTop");
        executeScript("window.scrollTo(0, 0);");
    }

    public void scrollToBottom() {
        log("scrollToBottom");
        executeScript("window.scrollTo(0, document.body.scrollHeight);");
    }

    // ================================================================== //
    //  PAUSE (Actions)
    // ================================================================== //

    /**
     * Pause for a duration inside an Actions chain.
     * Standalone version — inserts a pause as a single-step action.
     */
    public void pause(long milliseconds) {
        log("pause " + milliseconds + "ms");
        try {
            new Actions(driver()).pause(Duration.ofMillis(milliseconds)).perform();
        } catch (Exception e) {
            LoggerManager.warn("[UIActions] pause failed: " + e.getMessage());
        }
    }

    // ================================================================== //
    //  DROPDOWN / SELECT
    // ================================================================== //

    public void selectByVisibleText(WebElement element, String text) {
        log("selectByVisibleText: '" + text + "'");
        try {
            waiter.waitForVisible(element);
            new Select(element).selectByVisibleText(text);
        } catch (Exception e) { fail("selectByVisibleText", element, e); }
    }

    public void selectByValue(WebElement element, String value) {
        log("selectByValue: '" + value + "'");
        try {
            waiter.waitForVisible(element);
            new Select(element).selectByValue(value);
        } catch (Exception e) { fail("selectByValue", element, e); }
    }

    public void selectByIndex(WebElement element, int index) {
        log("selectByIndex: " + index);
        try {
            waiter.waitForVisible(element);
            new Select(element).selectByIndex(index);
        } catch (Exception e) { fail("selectByIndex", element, e); }
    }

    public String getSelectedOption(WebElement element) {
        try { return new Select(element).getFirstSelectedOption().getText(); }
        catch (Exception e) { fail("getSelectedOption", element, e); return ""; }
    }

    public List<String> getAllOptions(WebElement element) {
        try {
            List<String> opts = new ArrayList<>();
            new Select(element).getOptions().forEach(o -> opts.add(o.getText()));
            return opts;
        } catch (Exception e) { fail("getAllOptions", element, e); return new ArrayList<>(); }
    }

    public void deselectAll(WebElement element) {
        log("deselectAll");
        try { new Select(element).deselectAll(); }
        catch (Exception e) { fail("deselectAll", element, e); }
    }

    // ================================================================== //
    //  STATE QUERIES
    // ================================================================== //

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
            waiter.waitForVisible(element);
            String t = element.getText();
            if (t == null || t.isBlank()) t = element.getAttribute("innerText");
            return t != null ? t.trim() : "";
        } catch (Exception e) { fail("getText", element, e); return ""; }
    }

    public String getAttribute(WebElement element, String attribute) {
        try { return element.getAttribute(attribute); }
        catch (Exception e) { fail("getAttribute[" + attribute + "]", element, e); return ""; }
    }

    public String getCssValue(WebElement element, String property) {
        try { return element.getCssValue(property); }
        catch (Exception e) { fail("getCssValue[" + property + "]", element, e); return ""; }
    }

    public String getTagName(WebElement element) {
        try { return element.getTagName(); }
        catch (Exception e) { fail("getTagName", element, e); return ""; }
    }

    public Dimension getSize(WebElement element) {
        try { return element.getSize(); }
        catch (Exception e) { fail("getSize", element, e); return new Dimension(0, 0); }
    }

    public Point getLocation(WebElement element) {
        try { return element.getLocation(); }
        catch (Exception e) { fail("getLocation", element, e); return new Point(0, 0); }
    }

    public int getElementCount(List<WebElement> elements) {
        return elements != null ? elements.size() : 0;
    }

    public boolean elementExists(WebElement element) {
        try { return element != null && element.isDisplayed(); }
        catch (Exception e) { return false; }
    }

    // ================================================================== //
    //  WAIT HELPERS
    // ================================================================== //

    public WebElement waitForElementVisible(WebElement element)  { return waiter.waitForVisible(element);   }
    public WebElement waitForElementClickable(WebElement element){ return waiter.waitForClickable(element); }
    public boolean    waitForInvisible(WebElement element)       { return waiter.waitForInvisible(element); }
    public boolean    waitForText(WebElement element, String text){ return waiter.waitForText(element, text);}

    // ================================================================== //
    //  JAVASCRIPT
    // ================================================================== //

    public void jsClick(WebElement element) {
        log("jsClick");
        try {
            ((JavascriptExecutor) driver()).executeScript("arguments[0].click();", element);
        } catch (Exception e) { fail("jsClick", element, e); }
    }

    public Object executeScript(String script, Object... args) {
        return ((JavascriptExecutor) driver()).executeScript(script, args);
    }

    /** Highlight an element with a red border for debugging/step screenshots. */
    public void highlightElement(WebElement element) {
        try {
            executeScript(
                "arguments[0].style.border='3px solid red'; " +
                "arguments[0].style.backgroundColor='#ffffcc';", element);
        } catch (Exception e) {
            LoggerManager.debug("[UIActions] highlight failed: " + e.getMessage());
        }
    }

    // ================================================================== //
    //  FRAME / WINDOW SWITCHING
    // ================================================================== //

    public void switchToFrame(int index) {
        log("switchToFrame by index: " + index);
        try { driver().switchTo().frame(index); }
        catch (Exception e) { fail("switchToFrame[" + index + "]", null, e); }
    }

    public void switchToFrame(String nameOrId) {
        log("switchToFrame: " + nameOrId);
        try { driver().switchTo().frame(nameOrId); }
        catch (Exception e) { fail("switchToFrame[" + nameOrId + "]", null, e); }
    }

    public void switchToFrame(WebElement frameElement) {
        log("switchToFrame by WebElement");
        try { driver().switchTo().frame(frameElement); }
        catch (Exception e) { fail("switchToFrame(element)", frameElement, e); }
    }

    public void switchToDefaultContent() {
        log("switchToDefaultContent");
        try { driver().switchTo().defaultContent(); }
        catch (Exception e) { fail("switchToDefaultContent", null, e); }
    }

    public String getCurrentWindowHandle() {
        return driver().getWindowHandle();
    }

    public Set<String> getAllWindowHandles() {
        return driver().getWindowHandles();
    }

    public void switchToWindow(String handle) {
        log("switchToWindow: " + handle);
        try { driver().switchTo().window(handle); }
        catch (Exception e) { fail("switchToWindow", null, e); }
    }

    public void switchToNewWindow() {
        log("switchToNewWindow");
        String original = driver().getWindowHandle();
        for (String handle : driver().getWindowHandles()) {
            if (!handle.equals(original)) {
                driver().switchTo().window(handle);
                log("Switched to new window: " + handle);
                return;
            }
        }
        LoggerManager.warn("[UIActions] No new window found to switch to");
    }

    public void closeCurrentWindow() {
        log("closeCurrentWindow");
        driver().close();
    }

    // ================================================================== //
    //  Private helpers
    // ================================================================== //

    private WebDriver driver() {
        return DriverManager.getDriver();
    }

    private void log(String action) {
        LoggerManager.step("[UIActions] " + action);
    }

    private void fail(String action, WebElement element, Exception e) {
        // 1. Capture screenshot
        String path = ScreenshotUtils.captureOnFailure("UIActions_" + action);
        LoggerManager.error("[UIActions] " + action + " failed. Screenshot: " + path
            + " | " + e.getMessage());

        // 2. FailureAnalyzer categorises
        try {
            FailureAnalyzer.FailureReport r = analyzer.analyse(
                action, e, DriverManager.hasDriver() ? driver() : null);
            LoggerManager.error("[FailureAnalyzer] category=" + r.getCategory()
                + " | suggestion=" + r.getSuggestion());
        } catch (Exception ignored) {}

        throw new RuntimeException("[UIActions." + action + "] " + e.getMessage(), e);
    }
}
