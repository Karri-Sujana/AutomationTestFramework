package com.project.core;

import org.openqa.selenium.WebElement;

import java.util.List;

/**
 * Core contract for all web interaction implementations.
 *
 * <p>All Selenium actions flow through this interface, making it trivial
 * to swap implementations (Selenium → Playwright bridge, Appium, etc.)
 * without touching test code.</p>
 *
 * <p>Design principle: every method accepts a {@link WebElement} directly,
 * keeping locator strategy concerns in the Page Object layer.</p>
 */
public interface IWebActionManager {

    // ------------------------------------------------------------------ //
    //  Click actions
    // ------------------------------------------------------------------ //

    void click(WebElement element);

    void doubleClick(WebElement element);

    void rightClick(WebElement element);

    void clickWithOffset(WebElement element, int xOffset, int yOffset);

    void clickIfVisible(WebElement element);

    // ------------------------------------------------------------------ //
    //  Input actions
    // ------------------------------------------------------------------ //

    void inputText(WebElement element, String text);

    void clearAndInputText(WebElement element, String text);

    void appendText(WebElement element, String text);

    void pressEnter(WebElement element);

    void pressTab(WebElement element);

    void pressKey(WebElement element, CharSequence... keys);

    // ------------------------------------------------------------------ //
    //  Dropdown
    // ------------------------------------------------------------------ //

    void selectByVisibleText(WebElement element, String text);

    void selectByValue(WebElement element, String value);

    void selectByIndex(WebElement element, int index);

    String getSelectedOption(WebElement element);

    List<String> getAllOptions(WebElement element);

    // ------------------------------------------------------------------ //
    //  Element state
    // ------------------------------------------------------------------ //

    boolean isDisplayed(WebElement element);

    boolean isEnabled(WebElement element);

    boolean isSelected(WebElement element);

    String getText(WebElement element);

    String getAttribute(WebElement element, String attribute);

    String getCssValue(WebElement element, String property);

    // ------------------------------------------------------------------ //
    //  Wait actions
    // ------------------------------------------------------------------ //

    WebElement waitUntilVisible(WebElement element);

    WebElement waitUntilClickable(WebElement element);

    boolean waitUntilInvisible(WebElement element);

    // ------------------------------------------------------------------ //
    //  Mouse actions
    // ------------------------------------------------------------------ //

    void hoverOver(WebElement element);

    void dragAndDrop(WebElement source, WebElement target);

    void scrollIntoView(WebElement element);

    // ------------------------------------------------------------------ //
    //  JavaScript
    // ------------------------------------------------------------------ //

    void jsClick(WebElement element);

    void jsScrollIntoView(WebElement element);

    Object executeScript(String script, Object... args);

    // ------------------------------------------------------------------ //
    //  File upload
    // ------------------------------------------------------------------ //

    void uploadFile(WebElement element, String absoluteFilePath);

    // ------------------------------------------------------------------ //
    //  Verification helpers
    // ------------------------------------------------------------------ //

    boolean elementExists(WebElement element);

    int getElementCount(List<WebElement> elements);
}
