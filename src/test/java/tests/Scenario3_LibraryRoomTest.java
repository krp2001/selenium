package tests;

import base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;
import pages.LibraryPage;
import utils.ExcelReader;
import utils.ScreenshotUtil;
import utils.TestReporter;

import java.util.List;
import java.util.Map;

/**
 * Scenario 3 - "Reserve a spot in Snell Library".
 *
 * <p>Campus / Seat Style / Capacity come from the {@code Scenario3} sheet
 * (no hardcoded values). Screenshots before/after each step land in
 * {@code Screenshots/Scenario3_LibraryRoom/}.
 */
public class Scenario3_LibraryRoomTest extends BaseTest {

    private static final String SCENARIO = "Scenario3_LibraryRoom";
    private static final String SHEET = "Scenario3";
    private static final String MY_NEU_URL = "https://me.northeastern.edu";

    @Test(description = "Scenario 3: reserve a study room at Snell Library (Boston, Individual Study)")
    public void reserveStudyRoom() {
        List<Map<String, String>> rows = ExcelReader.getSheetData(DATA_FILE, SHEET);
        Assert.assertFalse(rows.isEmpty(), "No data in sheet " + SHEET);
        Map<String, String> data = rows.get(0);
        Map<String, String> cred = loginCredentials();

        TestReporter.setExpected("The Snell Library booking page for "
                + data.get("Campus") + " / " + data.get("SeatStyle") + " is displayed");

        // (a) Login (shared session logs in once) then open the library site.
        ScreenshotUtil.capture(driver, SCENARIO, "step-login-before");
        loginOnce(MY_NEU_URL, cred.get("Username"), cred.get("Password"));
        ScreenshotUtil.capture(driver, SCENARIO, "step-login-after");

        LibraryPage library = new LibraryPage(driver);

        ScreenshotUtil.capture(driver, SCENARIO, "step-a-open-before");
        library.open();
        library.dismissCookieBanner();
        ScreenshotUtil.capture(driver, SCENARIO, "step-a-open-after");

        // (b) Reserve a Study Room.
        ScreenshotUtil.capture(driver, SCENARIO, "step-b-reserve-before");
        library.clickReserveStudyRoom();
        ScreenshotUtil.capture(driver, SCENARIO, "step-b-reserve-after");

        // (c) Select campus.
        ScreenshotUtil.capture(driver, SCENARIO, "step-c-campus-before");
        library.selectCampus(data.get("Campus"));
        ScreenshotUtil.capture(driver, SCENARIO, "step-c-campus-after");

        // (d) Book a Room.
        ScreenshotUtil.capture(driver, SCENARIO, "step-d-bookaroom-before");
        library.clickBookARoom();
        ScreenshotUtil.capture(driver, SCENARIO, "step-d-bookaroom-after");

        // (e) Seat Style + Capacity.
        ScreenshotUtil.capture(driver, SCENARIO, "step-e-filters-before");
        library.selectSeatStyle(data.get("SeatStyle"));
        library.selectCapacity(data.get("Capacity"));
        ScreenshotUtil.capture(driver, SCENARIO, "step-e-filters-after");

        // (f) Scroll to the end of the page.
        library.scrollToEndOfPage();
        ScreenshotUtil.capture(driver, SCENARIO, "step-f-scrolled-bottom");

        // Assertion: the booking page rendered.
        boolean shown = library.isBookingPageDisplayed(data.get("SeatStyle"));
        TestReporter.setActual("bookingPageDisplayed = " + shown);
        Assert.assertTrue(shown, "The Snell Library booking page did not load as expected");
    }
}
