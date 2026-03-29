package com.project.testComponents;

import com.project.actions.AlertActions;
import com.project.actions.UIActions;
import com.project.driver.BrowserManager;
import com.project.driver.DriverManager;
import com.project.pageobjects.SampleSitePage;
import com.project.utils.LoggerManager;
import com.project.utils.WaitUtils;

import java.util.List;

/**
 * SampleSiteComponent — all business-level interactions for
 * https://artoftesting.com/samplesiteforselenium
 *
 * Uses UIActions and AlertActions.
 */
public class SampleSiteComponent {

    private final SampleSitePage page;
    private final UIActions ui;
    private final AlertActions alerts;

    private static final String SITE_URL = "https://artoftesting.com/samplesiteforselenium";

    public SampleSiteComponent() {
        this.page = new SampleSitePage();
        this.ui = new UIActions();
        this.alerts = new AlertActions();
    }

    // ------------------------------------------------------------------ //
    // Navigation
    // ------------------------------------------------------------------ //

    public SampleSiteComponent navigate() {
        LoggerManager.step("Navigate to sample site");
        BrowserManager.navigateTo(SITE_URL);
        WaitUtils.forPageLoad();
        return this;
    }

    public String getCurrentUrl() { return BrowserManager.getCurrentUrl(); }
    public String getPageTitle()  { return DriverManager.getDriver().getTitle(); }

    // ------------------------------------------------------------------ //
    // Page state queries
    // ------------------------------------------------------------------ //

    public boolean isPageLoaded()              { return ui.isDisplayed(page.submitButton); }
    public boolean isFirstNameFieldDisplayed() { return ui.isDisplayed(page.firstNameTextbox); }
    public boolean isLastNameFieldDisplayed()  { return ui.isDisplayed(page.lastNameTextbox); }
    public boolean isDropdownDisplayed()       { return ui.isDisplayed(page.dropdown); }
    public boolean isRadioYesDisplayed()       { return ui.isDisplayed(page.radioYes); }
    public boolean isCheckbox1Displayed()      { return ui.isDisplayed(page.checkbox1); }
    public boolean isAlertButtonDisplayed()    { return ui.isDisplayed(page.alertButton); }

    public int getCheckboxCount() { return ui.getElementCount(page.allCheckboxes); }

    // ------------------------------------------------------------------ //
    // Button interactions
    // ------------------------------------------------------------------ //

    public SampleSiteComponent clickSubmitButton() {
        LoggerManager.step("Click submit button");
        ui.click(page.submitButton);
        return this;
    }

    public SampleSiteComponent doubleClickButton() {
        LoggerManager.step("Double-click the button");
        ui.doubleClick(page.doubleClickButton);
        return this;
    }

    // ------------------------------------------------------------------ //
    // Link
    // ------------------------------------------------------------------ //

    public SampleSiteComponent clickSampleLink() {
        LoggerManager.step("Click sample link");
        ui.click(page.sampleLink);
        return this;
    }

    public void hoverOverSampleLink() {
        LoggerManager.step("Hover over sample link");
        ui.hover(page.sampleLink);
    }

    // ------------------------------------------------------------------ //
    // Text fields
    // ------------------------------------------------------------------ //

    public SampleSiteComponent enterFirstName(String name) {
        LoggerManager.step("Enter first name: " + name);
        ui.clearAndType(page.firstNameTextbox, name);
        return this;
    }

    public SampleSiteComponent enterLastName(String name) {
        LoggerManager.step("Enter last name: " + name);
        ui.clearAndType(page.lastNameTextbox, name);
        return this;
    }

    public SampleSiteComponent enterTextArea(String text) {
        LoggerManager.step("Enter text area");
        ui.clearAndType(page.textArea, text);
        return this;
    }

    public String getFirstNameValue() { return ui.getAttribute(page.firstNameTextbox, "value"); }
    public String getLastNameValue()  { return ui.getAttribute(page.lastNameTextbox, "value"); }
    public String getTextAreaValue()  { return ui.getAttribute(page.textArea, "value"); }

    // ------------------------------------------------------------------ //
    // Dropdown
    // ------------------------------------------------------------------ //

    public SampleSiteComponent selectDropdownByVisibleText(String text) {
        LoggerManager.step("Select dropdown: " + text);
        ui.selectByVisibleText(page.dropdown, text);
        return this;
    }

    public SampleSiteComponent selectDropdownByIndex(int index) {
        LoggerManager.step("Select dropdown index: " + index);
        ui.selectByIndex(page.dropdown, index);
        return this;
    }

    public String getSelectedDropdownOption() { return ui.getSelectedOption(page.dropdown); }
    public List<String> getAllDropdownOptions() { return ui.getAllOptions(page.dropdown); }

    // ------------------------------------------------------------------ //
    // Radio buttons
    // ------------------------------------------------------------------ //

    public SampleSiteComponent selectRadioYes() {
        LoggerManager.step("Select radio: Yes");
        if (!ui.isSelected(page.radioYes)) ui.click(page.radioYes);
        return this;
    }

    public SampleSiteComponent selectRadioNo() {
        LoggerManager.step("Select radio: No");
        if (!ui.isSelected(page.radioNo)) ui.click(page.radioNo);
        return this;
    }

    public boolean isRadioYesSelected() { return ui.isSelected(page.radioYes); }
    public boolean isRadioNoSelected()  { return ui.isSelected(page.radioNo); }

    // ------------------------------------------------------------------ //
    // Checkboxes
    // ------------------------------------------------------------------ //

    public SampleSiteComponent checkCheckbox1() {
        if (!ui.isSelected(page.checkbox1)) ui.click(page.checkbox1);
        return this;
    }

    public SampleSiteComponent checkCheckbox2() {
        if (!ui.isSelected(page.checkbox2)) ui.click(page.checkbox2);
        return this;
    }

    public SampleSiteComponent uncheckCheckbox1() {
        if (ui.isSelected(page.checkbox1)) ui.click(page.checkbox1);
        return this;
    }

    public SampleSiteComponent uncheckCheckbox2() {
        if (ui.isSelected(page.checkbox2)) ui.click(page.checkbox2);
        return this;
    }

    public boolean isCheckbox1Selected() { return ui.isSelected(page.checkbox1); }
    public boolean isCheckbox2Selected() { return ui.isSelected(page.checkbox2); }

    // ------------------------------------------------------------------ //
    // Alerts
    // ------------------------------------------------------------------ //

    public String clickAlertAndAccept() {
        LoggerManager.step("Click alert button and accept");
        ui.click(page.alertButton);
        return alerts.acceptAlert();
    }

    public boolean clickConfirmAndAccept() {
        LoggerManager.step("Click confirm and accept");
        ui.click(page.confirmButton);
        alerts.acceptAlert();
        return true;
    }

    public boolean clickConfirmAndDismiss() {
        LoggerManager.step("Click confirm and dismiss");
        ui.click(page.confirmButton);
        alerts.dismissAlert();
        return true;
    }

    // ------------------------------------------------------------------ //
    // Drag and Drop
    // ------------------------------------------------------------------ //

    public SampleSiteComponent dragSourceToTarget() {
        LoggerManager.step("Drag source image to drop target");
        ui.dragAndDrop(page.dragSource, page.dropTarget);
        return this;
    }

    public SampleSiteComponent dragManual() {
        LoggerManager.step("Drag using manual method");
        ui.dragAndDropManual(page.dragSource, page.dropTarget);
        return this;
    }

    // ------------------------------------------------------------------ //
    // Composite Form Fill
    // ------------------------------------------------------------------ //

    public SampleSiteComponent completeForm(String firstName, String lastName,
                                            String comment, String dropdownText,
                                            boolean selectYes,
                                            boolean check1, boolean check2) {

        LoggerManager.step("Complete form: " + firstName + " " + lastName);

        enterFirstName(firstName);
        enterLastName(lastName);
        enterTextArea(comment);
        selectDropdownByVisibleText(dropdownText);

        if (selectYes)
            selectRadioYes();
        else
            selectRadioNo();

        if (check1)
            checkCheckbox1();

        if (check2)
            checkCheckbox2();

        return this;
    }
}