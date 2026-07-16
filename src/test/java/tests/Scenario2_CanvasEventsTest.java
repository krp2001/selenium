package tests;

import base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;
import pages.CanvasCalendarPage;
import utils.ExcelReader;
import utils.ScreenshotUtil;
import utils.TestReporter;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Scenario 2 - "Add two events for yourself" in the Canvas calendar.
 *
 * <p>Reads two event rows from the {@code Scenario2} sheet and creates both
 * iteratively via the full Canvas event editor (data-driven, no hardcoded values).
 * A screenshot is taken around each step into
 * {@code Screenshots/Scenario2_CanvasEvents/}.
 */
public class Scenario2_CanvasEventsTest extends BaseTest {

    private static final String SCENARIO = "Scenario2_CanvasEvents";
    private static final String DATA_FILE = "src/test/resources/testdata/testdata.xlsx";
    private static final String SHEET = "Scenario2";
    private static final String MY_NEU_URL = "https://me.northeastern.edu";
    private static final int REQUIRED_EVENTS = 2;

    @Test(description = "Scenario 2: add two data-driven events to the Canvas calendar")
    public void addTwoCalendarEvents() {
        List<Map<String, String>> events = ExcelReader.getSheetData(DATA_FILE, SHEET);
        Assert.assertTrue(events.size() >= REQUIRED_EVENTS,
                "The Scenario2 sheet must contain at least " + REQUIRED_EVENTS + " events; found " + events.size());

        TestReporter.setExpected(REQUIRED_EVENTS + " data-driven events are created and visible in Canvas");

        // (a) Log in (once for the suite) and open the Canvas calendar.
        Map<String, String> cred = loginCredentials();
        ScreenshotUtil.capture(driver, SCENARIO, "step-a-login-before");
        loginOnce(MY_NEU_URL, cred.get("Username"), cred.get("Password"));
        ScreenshotUtil.capture(driver, SCENARIO, "step-a-login-after");

        CanvasCalendarPage calendar = new CanvasCalendarPage(driver);

        ScreenshotUtil.capture(driver, SCENARIO, "step-a-open-calendar-before");
        calendar.openCalendar();
        ScreenshotUtil.capture(driver, SCENARIO, "step-a-open-calendar-after");

        // (b) Create each event iteratively from the Excel rows.
        int index = 1;
        for (Map<String, String> event : events) {
            String title = event.get("Title");
            String label = "event" + index + "-" + title.replaceAll("\\s+", "_");

            ScreenshotUtil.capture(driver, SCENARIO, "step-b-" + label + "-open-editor");
            calendar.openEventEditor();
            calendar.populateEvent(event);
            ScreenshotUtil.capture(driver, SCENARIO, "step-b-" + label + "-filled");

            calendar.submitEvent();
            boolean visible = calendar.isEventVisible(title, 30);
            ScreenshotUtil.capture(driver, SCENARIO, "step-b-" + label + "-created");
            Assert.assertTrue(visible, "Canvas calendar does not show the created event: " + title);
            index++;
        }

        TestReporter.setActual("Created events: "
                + events.stream().map(e -> e.get("Title")).collect(Collectors.joining(", ")));
    }
}
