package com.project.pageobjects;

import com.project.driver.DriverManager;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.PageFactory;

import java.util.List;

/**
 * SamplePage — verified Page Object for https://artoftesting.com/samplesiteforselenium
 *
 * RULE:
 * @FindBy locators + PageFactory ONLY
 * No logic
 */
public class SampleSitePage {

    // ------------------------------------------------------------------ //
    //  Link
    // ------------------------------------------------------------------ //

    @FindBy(linkText = "This is a link")
    public WebElement sampleLink;

    // ------------------------------------------------------------------ //
    //  Textboxes
    // ------------------------------------------------------------------ //

    @FindBy(id = "fname")
    public WebElement firstNameTextbox;

    @FindBy(id = "lname")
    public WebElement lastNameTextbox;

    // Correct ID (case-sensitive)
    @FindBy(id = "idOfTextarea")
    public WebElement textArea;

    // ------------------------------------------------------------------ //
    //  Buttons
    // ------------------------------------------------------------------ //

    @FindBy(id = "idOfButton")
    public WebElement submitButton;

    // Correct success message locator
    @FindBy(id = "demo")
    public WebElement successMessage;

    @FindBy(id = "dblClkBtn")
    public WebElement doubleClickButton;

    // Correct double click result
    @FindBy(id = "demo")
    public WebElement doubleClickResult;

    // ------------------------------------------------------------------ //
    //  Alert / Confirm
    // ------------------------------------------------------------------ //

    @FindBy(xpath = "//button[contains(text(),'Generate Alert Box')]")
    public WebElement alertButton;

    @FindBy(xpath = "//button[contains(text(),'Generate Confirm Box')]")
    public WebElement confirmButton;

    // ------------------------------------------------------------------ //
    //  Drag and Drop
    // ------------------------------------------------------------------ //

    @FindBy(id = "sourceImage")
    public WebElement dragSource;

    @FindBy(id = "targetDiv")
    public WebElement dropTarget;

    // ------------------------------------------------------------------ //
    //  Dropdown
    // ------------------------------------------------------------------ //

    @FindBy(id = "testingDropdown")
    public WebElement dropdown;

    // ------------------------------------------------------------------ //
    //  Radio buttons
    // ------------------------------------------------------------------ //

    @FindBy(xpath = "//input[@type='radio' and @value='male']")
    public WebElement radioYes;

    @FindBy(xpath = "//input[@type='radio' and @value='female']")
    public WebElement radioNo;

    // ------------------------------------------------------------------ //
    //  Checkboxes
    // ------------------------------------------------------------------ //

    @FindBy(xpath = "//input[@type='checkbox' and @value='Automation']")
    public WebElement checkbox1;

    @FindBy(xpath = "//input[@type='checkbox' and @value='Performance']")
    public WebElement checkbox2;

    @FindBy(xpath = "//input[@type='checkbox']")
    public List<WebElement> allCheckboxes;

    // ------------------------------------------------------------------ //
    //  Table
    // ------------------------------------------------------------------ //

    @FindBy(xpath = "//table")
    public WebElement sampleTable;

    @FindBy(xpath = "//table//tr[position()>1]")
    public List<WebElement> tableDataRows;

    @FindBy(xpath = "//table//th")
    public List<WebElement> tableHeaders;

    // ------------------------------------------------------------------ //
    //  Constructor
    // ------------------------------------------------------------------ //

    public SampleSitePage() {
        PageFactory.initElements(DriverManager.getDriver(), this);
    }
}