package tests;

import base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;
import pages.AcademicCalendarPage;
import utils.ExcelReader;
import utils.ScreenshotUtil;
import utils.TestReporter;

import java.util.List;
import java.util.Map;

/**
 * Scenario 5 - "Update the Academic Calendar".
 *
 * <p>Navigates the Student Hub to the Registrar's Academic Calendar, unchecks one
 * calendar checkbox (value from the {@code Scenario5} sheet), and verifies the
 * "Add to My Calendar" button is displayed. Screenshots before/after each step
 * land in {@code Screenshots/Scenario5_AcademicCalendar/}.
 *
 * <p>Navigation locators are verified (same as Scenario 1); the Registrar-page
 * elements are placeholders until captured live.
 */
public class Scenario5_AcademicCalendarTest extends BaseTest {

    private static final String SCENARIO = "Scenario5_AcademicCalendar";
    private static final String DATA_FILE = "src/test/resources/testdata/testdata.xlsx";
    private static final String SHEET = "Scenario5";
    private static final String MY_NEU_URL = "https://me.northeastern.edu";

    @Test(description = "Scenario 5: update the Academic Calendar and verify 'Add to My Calendar' is shown")
    public void updateAcademicCalendar() {
        List<Map<String, String>> rows = ExcelReader.getSheetData(DATA_FILE, SHEET);
        Assert.assertFalse(rows.isEmpty(), "No data in sheet " + SHEET);
        Map<String, String> data = rows.get(0);
        Map<String, String> cred = loginCredentials();

        // (a) Login (shared session) and launch the Student Hub.
        ScreenshotUtil.capture(driver, SCENARIO, "step-login-before");
        loginOnce(MY_NEU_URL, cred.get("Username"), cred.get("Password"));
        ScreenshotUtil.capture(driver, SCENARIO, "step-login-after");

        AcademicCalendarPage page = new AcademicCalendarPage(driver);

        ScreenshotUtil.capture(driver, SCENARIO, "step-a-hub-before");
        page.launchStudentHub();
        page.clickResources();
        ScreenshotUtil.capture(driver, SCENARIO, "step-a-resources-after");

        // (b) Academics, Classes & Registration.
        ScreenshotUtil.capture(driver, SCENARIO, "step-b-academics-before");
        page.clickAcademicsClassesRegistration();
        ScreenshotUtil.capture(driver, SCENARIO, "step-b-academics-after");

        // (c) Academic Calendar.
        ScreenshotUtil.capture(driver, SCENARIO, "step-c-acadcal-before");
        page.clickAcademicCalendar();
        ScreenshotUtil.capture(driver, SCENARIO, "step-c-acadcal-after");

        // (d) Academic Calendar under NU Registrar (may open a new tab).
        ScreenshotUtil.capture(driver, SCENARIO, "step-d-registrar-before");
        page.clickRegistrarAcademicCalendar();
        ScreenshotUtil.capture(driver, SCENARIO, "step-d-registrar-after");

        // (e) Focus the calendar-controls frame and scroll to the calendars.
        page.navigateToCalendarControls();
        ScreenshotUtil.capture(driver, SCENARIO, "step-e-scrolled-to-calendars");

        // (f) Uncheck one checkbox (any currently-selected calendar).
        ScreenshotUtil.capture(driver, SCENARIO, "step-f-uncheck-before");
        String unchecked = page.uncheckOneCheckbox();
        ScreenshotUtil.capture(driver, SCENARIO, "step-f-uncheck-after");

        // (g) Verify "Add to My Calendar" button is displayed.
        boolean addButtonShown = page.isAddToMyCalendarDisplayed();
        ScreenshotUtil.capture(driver, SCENARIO, "step-g-verify-add-button");
        TestReporter.record(
                "One calendar is unchecked and 'Add to My Calendar' is displayed",
                "unchecked \"" + unchecked + "\"; addToMyCalendarDisplayed = " + addButtonShown);
        Assert.assertTrue(addButtonShown, "'Add to My Calendar' button was not displayed");
    }
}
