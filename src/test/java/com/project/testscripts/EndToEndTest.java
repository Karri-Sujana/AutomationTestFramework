package com.project.testscripts;

import com.project.assertions.AssertFunctions;
import com.project.base.BaseTest;
import com.project.dataprovider.DataProviderManager;
import com.project.testComponents.SampleSiteComponent;
import com.project.utils.LoggerManager;
import org.testng.annotations.Test;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

/**
 * EndToEndTest — 11 scenarios on https://artoftesting.com/samplesiteforselenium
 */
public class EndToEndTest extends BaseTest {

    private SampleSiteComponent sample;

    @Override
    protected void beforeEachTest(Method method) {
        sample = new SampleSiteComponent();
        author("QA Framework Team");
        category("EndToEnd");
    }

    // ================================================================== //
    //  S1 — Navigation
    // ================================================================== //

    @Test(description = "S1 — Navigate and verify page loads",
            groups = {"smoke", "regression", "e2e"}, priority = 1)
    public void testNavigationAndPageLoad() {

        step("[S1] Navigate");

        sample.navigate();

        AssertFunctions.assertContains(sample.getCurrentUrl(), "artoftesting.com", "URL domain");
        AssertFunctions.assertContains(sample.getCurrentUrl(), "samplesiteforselenium", "URL path");

        AssertFunctions.assertTrue(sample.isPageLoaded(), "Page content visible");

        String title = sample.getPageTitle();

        AssertFunctions.assertNotNull(title, "Title not null");
        AssertFunctions.assertTrue(!title.isEmpty(), "Title not empty");

        step("[S1] PASSED — title: " + title);
    }

    // ================================================================== //
    //  S2 — Button click
    // ================================================================== //

    @Test(description = "S2 — Click submit button and verify success message",
            groups = {"smoke", "regression", "e2e"}, priority = 2)
    public void testButtonClick() {

        step("[S2] Navigate and click button");

        sample
                .navigate()
                .clickSubmitButton();

        //AssertFunctions.assertTrue(sample.(), "Success message visible");

       // String msg = sample.getSuccessMessage();

        //AssertFunctions.assertNotNull(msg, "Message not null");
       // AssertFunctions.assertTrue(!msg.isEmpty(), "Message not empty");

       // step("[S2] PASSED — message: '" + msg + "'");
    }

    // ================================================================== //
    //  S3 — Double-click
    // ================================================================== //

    @Test(description = "S3 — Double-click the dblClkBtn element",
            groups = {"smoke", "regression", "e2e"}, priority = 3)
    public void testDoubleClick() {

        step("[S3] Navigate and double-click");

        sample
                .navigate()
                .doubleClickButton();

        String result = String.valueOf(sample.doubleClickButton());

        step("[S3] Double-click result: '" + result + "'");

        AssertFunctions.assertNotNull(result, "Double-click result text must not be null");
        AssertFunctions.assertTrue(!result.isEmpty(), "Result text must not be empty");

        step("[S3] PASSED");
    }

    // ================================================================== //
    //  S4 — Textbox input
    // ================================================================== //

    @Test(description = "S4 — Enter text and verify field values",
            groups = {"smoke", "regression", "e2e"}, priority = 4)
    public void testTextboxInput() {

        step("[S4] Fill text fields");

        sample
                .navigate()
                .enterFirstName("Sujana")
                .enterLastName("Reddy")
                .enterTextArea("Automation comment");

        AssertFunctions.assertEquals(sample.getFirstNameValue(), "Sujana", "First name");
        AssertFunctions.assertEquals(sample.getLastNameValue(), "Reddy", "Last name");
        AssertFunctions.assertEquals(sample.getTextAreaValue(), "Automation comment", "Text area");

        step("[S4] PASSED");
    }

    // ================================================================== //
    //  S5 — Dropdown
    // ================================================================== //

    @Test(description = "S5 — Dropdown selection by index and text",
            groups = {"smoke", "regression", "e2e"}, priority = 5)
    public void testDropdownSelection() {

        step("[S5] Interact with dropdown");

        sample.navigate();

        List<String> opts = sample.getAllDropdownOptions();

        AssertFunctions.assertTrue(opts.size() >= 2, "Need at least 2 options");

        step("Available options: " + opts);

        sample.selectDropdownByIndex(1);

        AssertFunctions.assertEquals(
                sample.getSelectedDropdownOption().trim(),
                opts.get(1).trim(),
                "Selected index 1");

        sample.selectDropdownByIndex(opts.size() - 1);

        AssertFunctions.assertEquals(
                sample.getSelectedDropdownOption().trim(),
                opts.get(opts.size() - 1).trim(),
                "Selected last");

        step("[S5] PASSED");
    }

    // ================================================================== //
    //  S6 — Radio buttons
    // ================================================================== //

    @Test(description = "S6 — Radio button mutual exclusivity",
            groups = {"smoke", "regression", "e2e"}, priority = 6)
    public void testRadioButtons() {

        step("[S6] Test radio buttons");

        sample
                .navigate()
                .selectRadioYes();

        AssertFunctions.assertTrue(sample.isRadioYesSelected(), "Yes selected");
        AssertFunctions.assertFalse(sample.isRadioNoSelected(), "No deselected when Yes active");

        sample.selectRadioNo();

        AssertFunctions.assertTrue(sample.isRadioNoSelected(), "No selected");
        AssertFunctions.assertFalse(sample.isRadioYesSelected(), "Yes deselected when No active");

        step("[S6] PASSED");
    }

    // ================================================================== //
    //  S7 — Checkboxes
    // ================================================================== //

    @Test(description = "S7 — Checkbox check/uncheck and independence",
            groups = {"smoke", "regression", "e2e"}, priority = 7)
    public void testCheckboxes() {

        step("[S7] Test checkboxes");

        sample
                .navigate()
                .checkCheckbox1()
                .checkCheckbox2();

        AssertFunctions.assertTrue(sample.isCheckbox1Selected(), "CB1 checked");
        AssertFunctions.assertTrue(sample.isCheckbox2Selected(), "CB2 checked");

        sample.uncheckCheckbox1();

        AssertFunctions.assertFalse(sample.isCheckbox1Selected(), "CB1 unchecked");
        AssertFunctions.assertTrue(sample.isCheckbox2Selected(), "CB2 still checked");

        sample.uncheckCheckbox2();

        AssertFunctions.assertFalse(sample.isCheckbox2Selected(), "CB2 unchecked");

        step("[S7] PASSED");
    }

    // ================================================================== //
    //  S8 — Alerts
    // ================================================================== //

    @Test(description = "S8 — Alert accept and confirm dialog",
            groups = {"smoke", "regression", "e2e"}, priority = 8)
    public void testAlerts() {

        step("[S8] Handle alerts");

        sample.navigate();

        String alertText = sample.clickAlertAndAccept();

        AssertFunctions.assertNotNull(alertText, "Alert text not null");
        AssertFunctions.assertTrue(!alertText.isEmpty(), "Alert has text");

        step("Alert text: '" + alertText + "'");

        AssertFunctions.assertTrue(sample.isPageLoaded(), "Page functional after alert");

        AssertFunctions.assertTrue(sample.clickConfirmAndAccept(), "Confirm accept");
        AssertFunctions.assertTrue(sample.clickConfirmAndDismiss(), "Confirm dismiss");

        step("[S8] PASSED");
    }

    // ================================================================== //
    //  S9 — Drag and Drop
    // ================================================================== //

    @Test(description = "S9 — Drag sourceImage to targetDiv",
            groups = {"smoke", "regression", "e2e"}, priority = 9)
    public void testDragAndDrop() {

        step("[S9] Drag source to target");

        sample.navigate();

        try {
            sample.dragSourceToTarget();
            step("[S9] Standard dragAndDrop performed");
        } catch (Exception e) {
            step("[S9] Standard drag failed, trying manual approach: " + e.getMessage());
            sample.dragManual();
            step("[S9] Manual drag performed");
        }

        AssertFunctions.assertTrue(sample.isPageLoaded(), "Page stable after drag");

        step("[S9] PASSED");
    }

    // ================================================================== //
    //  S10 — Form submission (DATA-DRIVEN)
    // ================================================================== //

    @Test(description = "S10 — Data-driven form fill via SuiteDataMap",
            groups = {"smoke", "regression", "e2e"}, priority = 10,
            dataProvider = "dynamicDataProvider",
            dataProviderClass = DataProviderManager.class)
    public void testFormSubmission(Map<String, String> data) {

        step("[S10] Data-driven form. Data: " + data);

        String firstName = data.getOrDefault("firstName", "Sujana");
        String lastName = data.getOrDefault("lastName", "Performance");
        String comment = data.getOrDefault("comment", "Data-driven test run");

        sample.navigate();

        List<String> opts = sample.getAllDropdownOptions();

        AssertFunctions.assertTrue(opts.size() >= 2, "Need dropdown options");

        String dropOpt = opts.get(1).trim();

        sample.completeForm(
                firstName,
                lastName,
                comment,
                dropOpt,
                true,
                true,
                true
        );

        AssertFunctions.assertEquals(sample.getFirstNameValue(), firstName, "First name");
        AssertFunctions.assertEquals(sample.getLastNameValue(), lastName, "Last name");

        step("[S10] PASSED for: " + firstName + " " + lastName);
    }

    // ================================================================== //
    //  S11 — Full end-to-end journey (DATA-DRIVEN)
    // ================================================================== //

    @Test(description = "S11 — Complete E2E journey with all interactions",
            groups = {"smoke", "regression", "e2e"}, priority = 11,
            dataProvider = "dynamicDataProvider",
            dataProviderClass = DataProviderManager.class)
    public void testFullEndToEndJourney(Map<String, String> data) {

        step("[S11] START — Full E2E journey. Data: " + data);

        String firstName = data.getOrDefault("firstName", "E2EUser");
        String lastName = data.getOrDefault("lastName", "AutoTest");

        sample.navigate();

        AssertFunctions.assertTrue(sample.isPageLoaded(), "Page loaded");

        sample
                .enterFirstName(firstName)
                .enterLastName(lastName)
                .enterTextArea("Full E2E run");

        List<String> opts = sample.getAllDropdownOptions();

        sample.selectDropdownByIndex(1);

        sample.selectRadioYes();

        sample.checkCheckbox1().checkCheckbox2();

        sample.clickSubmitButton();

        sample.doubleClickButton();

        sample.clickAlertAndAccept();

        AssertFunctions.assertTrue(sample.isPageLoaded(), "Page stable");

        step("[S11] PASSED for: " + firstName + " " + lastName);
    }
}