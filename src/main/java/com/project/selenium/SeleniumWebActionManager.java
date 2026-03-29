package com.project.selenium;

import com.project.ai.SmartWaitEngine;
import com.project.core.IWebActionManager;
import com.project.driver.DriverManager;
import com.project.utils.LoggerManager;
import org.openqa.selenium.*;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.Select;

import java.util.ArrayList;
import java.util.List;

/**
 * Concrete Selenium implementation of {@link IWebActionManager}.
 *
 * <p>Every public method:</p>
 * <ul>
 *   <li>Delegates waits to {@link SmartWaitEngine} before acting</li>
 *   <li>Wraps exceptions with descriptive messages</li>
 *   <li>Logs each action at DEBUG level for traceability</li>
 * </ul>
 *
 * <p>This class is NOT instantiated directly by test code. All test
 * interactions go through {@link com.project.actions.WebActions}.</p>
 */
public class SeleniumWebActionManager implements IWebActionManager {

    private final SmartWaitEngine waitEngine;

    public SeleniumWebActionManager() {
        this.waitEngine = new SmartWaitEngine();
    }

    // ------------------------------------------------------------------ //
    //  Click actions
    // ------------------------------------------------------------------ //

    @Override
    public void click(WebElement element) {
        try {
            waitEngine.waitForClickable(element);
            LoggerManager.debug("Click: " + describeElement(element));
            element.click();
        } catch (ElementClickInterceptedException e) {
            LoggerManager.warn("Click intercepted, retrying via JS: " + describeElement(element));
            jsClick(element);
        } catch (Exception e) {
            throw new RuntimeException("Failed to click element: " + describeElement(element), e);
        }
    }

    @Override
    public void doubleClick(WebElement element) {
        try {
            waitEngine.waitForClickable(element);
            LoggerManager.debug("DoubleClick: " + describeElement(element));
            new Actions(DriverManager.getDriver()).doubleClick(element).perform();
        } catch (Exception e) {
            throw new RuntimeException("Failed to double-click element: " + describeElement(element), e);
        }
    }

    @Override
    public void rightClick(WebElement element) {
        try {
            waitEngine.waitForVisible(element);
            LoggerManager.debug("RightClick: " + describeElement(element));
            new Actions(DriverManager.getDriver()).contextClick(element).perform();
        } catch (Exception e) {
            throw new RuntimeException("Failed to right-click element: " + describeElement(element), e);
        }
    }

    @Override
    public void clickWithOffset(WebElement element, int xOffset, int yOffset) {
        try {
            waitEngine.waitForClickable(element);
            LoggerManager.debug("ClickWithOffset (" + xOffset + "," + yOffset + "): " + describeElement(element));
            new Actions(DriverManager.getDriver()).moveToElement(element, xOffset, yOffset).click().perform();
        } catch (Exception e) {
            throw new RuntimeException("Failed to click with offset: " + describeElement(element), e);
        }
    }

    @Override
    public void clickIfVisible(WebElement element) {
        try {
            if (isDisplayed(element)) {
                click(element);
            } else {
                LoggerManager.debug("ClickIfVisible: element not visible, skipping");
            }
        } catch (Exception e) {
            LoggerManager.debug("ClickIfVisible: element not present, skipping");
        }
    }

    // ------------------------------------------------------------------ //
    //  Input actions
    // ------------------------------------------------------------------ //

    @Override
    public void inputText(WebElement element, String text) {
        try {
            waitEngine.waitForVisible(element);
            LoggerManager.debug("InputText '" + text + "' into: " + describeElement(element));
            element.sendKeys(text);
        } catch (Exception e) {
            throw new RuntimeException("Failed to input text into element: " + describeElement(element), e);
        }
    }

    @Override
    public void clearAndInputText(WebElement element, String text) {
        try {
            waitEngine.waitForVisible(element);
            LoggerManager.debug("ClearAndInputText '" + text + "' into: " + describeElement(element));
            element.clear();
            element.sendKeys(text);
        } catch (Exception e) {
            throw new RuntimeException("Failed to clear and input text: " + describeElement(element), e);
        }
    }

    @Override
    public void appendText(WebElement element, String text) {
        try {
            waitEngine.waitForVisible(element);
            LoggerManager.debug("AppendText '" + text + "' to: " + describeElement(element));
            element.sendKeys(text);
        } catch (Exception e) {
            throw new RuntimeException("Failed to append text: " + describeElement(element), e);
        }
    }

    @Override
    public void pressEnter(WebElement element) {
        try {
            LoggerManager.debug("PressEnter on: " + describeElement(element));
            element.sendKeys(Keys.ENTER);
        } catch (Exception e) {
            throw new RuntimeException("Failed to press Enter: " + describeElement(element), e);
        }
    }

    @Override
    public void pressTab(WebElement element) {
        try {
            LoggerManager.debug("PressTab on: " + describeElement(element));
            element.sendKeys(Keys.TAB);
        } catch (Exception e) {
            throw new RuntimeException("Failed to press Tab: " + describeElement(element), e);
        }
    }

    @Override
    public void pressKey(WebElement element, CharSequence... keys) {
        try {
            LoggerManager.debug("PressKey on: " + describeElement(element));
            element.sendKeys(keys);
        } catch (Exception e) {
            throw new RuntimeException("Failed to press key(s): " + describeElement(element), e);
        }
    }

    // ------------------------------------------------------------------ //
    //  Dropdown
    // ------------------------------------------------------------------ //

    @Override
    public void selectByVisibleText(WebElement element, String text) {
        try {
            waitEngine.waitForVisible(element);
            LoggerManager.debug("SelectByVisibleText '" + text + "': " + describeElement(element));
            new Select(element).selectByVisibleText(text);
        } catch (Exception e) {
            throw new RuntimeException("Failed to select by text '" + text + "': " + describeElement(element), e);
        }
    }

    @Override
    public void selectByValue(WebElement element, String value) {
        try {
            waitEngine.waitForVisible(element);
            LoggerManager.debug("SelectByValue '" + value + "': " + describeElement(element));
            new Select(element).selectByValue(value);
        } catch (Exception e) {
            throw new RuntimeException("Failed to select by value '" + value + "': " + describeElement(element), e);
        }
    }

    @Override
    public void selectByIndex(WebElement element, int index) {
        try {
            waitEngine.waitForVisible(element);
            LoggerManager.debug("SelectByIndex " + index + ": " + describeElement(element));
            new Select(element).selectByIndex(index);
        } catch (Exception e) {
            throw new RuntimeException("Failed to select by index " + index + ": " + describeElement(element), e);
        }
    }

    @Override
    public String getSelectedOption(WebElement element) {
        try {
            return new Select(element).getFirstSelectedOption().getText();
        } catch (Exception e) {
            throw new RuntimeException("Failed to get selected option: " + describeElement(element), e);
        }
    }

    @Override
    public List<String> getAllOptions(WebElement element) {
        try {
            List<String> options = new ArrayList<>();
            new Select(element).getOptions().forEach(opt -> options.add(opt.getText()));
            return options;
        } catch (Exception e) {
            throw new RuntimeException("Failed to get all options: " + describeElement(element), e);
        }
    }

    // ------------------------------------------------------------------ //
    //  Element state
    // ------------------------------------------------------------------ //

    @Override
    public boolean isDisplayed(WebElement element) {
        try {
            return element.isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public boolean isEnabled(WebElement element) {
        try {
            return element.isEnabled();
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public boolean isSelected(WebElement element) {
        try {
            return element.isSelected();
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public String getText(WebElement element) {
        try {
            waitEngine.waitForVisible(element);
            String text = element.getText();
            if (text == null || text.isBlank()) {
                text = element.getAttribute("innerText");
            }
            LoggerManager.debug("GetText '" + text + "' from: " + describeElement(element));
            return text != null ? text.trim() : "";
        } catch (Exception e) {
            throw new RuntimeException("Failed to get text from element: " + describeElement(element), e);
        }
    }

    @Override
    public String getAttribute(WebElement element, String attribute) {
        try {
            return element.getAttribute(attribute);
        } catch (Exception e) {
            throw new RuntimeException("Failed to get attribute '" + attribute + "': " + describeElement(element), e);
        }
    }

    @Override
    public String getCssValue(WebElement element, String property) {
        try {
            return element.getCssValue(property);
        } catch (Exception e) {
            throw new RuntimeException("Failed to get CSS value '" + property + "': " + describeElement(element), e);
        }
    }

    // ------------------------------------------------------------------ //
    //  Wait actions
    // ------------------------------------------------------------------ //

    @Override
    public WebElement waitUntilVisible(WebElement element) {
        return waitEngine.waitForVisible(element);
    }

    @Override
    public WebElement waitUntilClickable(WebElement element) {
        return waitEngine.waitForClickable(element);
    }

    @Override
    public boolean waitUntilInvisible(WebElement element) {
        return waitEngine.waitForInvisible(element);
    }

    // ------------------------------------------------------------------ //
    //  Mouse actions
    // ------------------------------------------------------------------ //

    @Override
    public void hoverOver(WebElement element) {
        try {
            waitEngine.waitForVisible(element);
            LoggerManager.debug("HoverOver: " + describeElement(element));
            new Actions(DriverManager.getDriver()).moveToElement(element).perform();
        } catch (Exception e) {
            throw new RuntimeException("Failed to hover over element: " + describeElement(element), e);
        }
    }

    @Override
    public void dragAndDrop(WebElement source, WebElement target) {
        try {
            waitEngine.waitForVisible(source);
            waitEngine.waitForVisible(target);
            LoggerManager.debug("DragAndDrop from: " + describeElement(source) + " to: " + describeElement(target));
            new Actions(DriverManager.getDriver()).dragAndDrop(source, target).perform();
        } catch (Exception e) {
            throw new RuntimeException("Failed to drag and drop", e);
        }
    }

    @Override
    public void scrollIntoView(WebElement element) {
        jsScrollIntoView(element);
    }

    // ------------------------------------------------------------------ //
    //  JavaScript
    // ------------------------------------------------------------------ //

    @Override
    public void jsClick(WebElement element) {
        try {
            LoggerManager.debug("JS Click: " + describeElement(element));
            ((JavascriptExecutor) DriverManager.getDriver())
                .executeScript("arguments[0].click();", element);
        } catch (Exception e) {
            throw new RuntimeException("Failed to JS click element: " + describeElement(element), e);
        }
    }

    @Override
    public void jsScrollIntoView(WebElement element) {
        try {
            ((JavascriptExecutor) DriverManager.getDriver())
                .executeScript("arguments[0].scrollIntoView({behavior:'smooth',block:'center'});", element);
        } catch (Exception e) {
            LoggerManager.warn("Failed to scroll into view: " + e.getMessage());
        }
    }

    @Override
    public Object executeScript(String script, Object... args) {
        return ((JavascriptExecutor) DriverManager.getDriver()).executeScript(script, args);
    }

    // ------------------------------------------------------------------ //
    //  File upload
    // ------------------------------------------------------------------ //

    @Override
    public void uploadFile(WebElement element, String absoluteFilePath) {
        try {
            LoggerManager.debug("UploadFile '" + absoluteFilePath + "': " + describeElement(element));
            element.sendKeys(absoluteFilePath);
        } catch (Exception e) {
            throw new RuntimeException("Failed to upload file: " + absoluteFilePath, e);
        }
    }

    // ------------------------------------------------------------------ //
    //  Verification helpers
    // ------------------------------------------------------------------ //

    @Override
    public boolean elementExists(WebElement element) {
        try {
            return element != null && element.isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public int getElementCount(List<WebElement> elements) {
        return elements != null ? elements.size() : 0;
    }

    // ------------------------------------------------------------------ //
    //  Private utilities
    // ------------------------------------------------------------------ //

    private String describeElement(WebElement element) {
        try {
            String tag  = element.getTagName();
            String id   = element.getAttribute("id");
            String name = element.getAttribute("name");
            String text = element.getText();

            StringBuilder sb = new StringBuilder("<").append(tag);
            if (id   != null && !id.isBlank())   sb.append(" id='").append(id).append("'");
            if (name != null && !name.isBlank())  sb.append(" name='").append(name).append("'");
            if (text != null && !text.isBlank())  sb.append(" text='").append(
                text.length() > 30 ? text.substring(0, 30) + "..." : text).append("'");
            sb.append(">");
            return sb.toString();
        } catch (Exception e) {
            return "[element description unavailable]";
        }
    }
}
