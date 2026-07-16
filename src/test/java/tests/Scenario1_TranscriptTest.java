package tests;

import base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;
import pages.TranscriptPage;
import utils.ExcelReader;
import utils.ScreenshotUtil;
import utils.TestReporter;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

/**
 * Scenario 1 - "Download the latest transcript".
 *
 * <p>Automates the NEU unofficial-transcript download flow end to end. All
 * inputs (credentials + transcript level/type) are read from Excel via
 * {@link ExcelReader}; nothing is hardcoded. A screenshot is captured before and
 * after every assignment step (a)-(g) into
 * {@code Screenshots/Scenario1_Transcript/}.
 *
 * <p>This test will not pass against the live site until (1) the placeholder
 * locators in {@link TranscriptPage} are replaced with real ones and (2) real
 * credentials are supplied in the Excel sheet. That is expected at this stage.
 * It is intentionally not yet wired into {@code testng.xml}, so
 * {@code mvn clean install} compiles it without executing it.
 */
public class Scenario1_TranscriptTest extends BaseTest {

    /** Screenshot sub-folder for this scenario. */
    private static final String SCENARIO = "Scenario1_Transcript";

    /** Data-driven inputs live here (path relative to the project root). */
    private static final String DATA_FILE = "src/test/resources/testdata/testdata.xlsx";
    private static final String SHEET = "Scenario1";

    /** Assignment step (a): entry point to the My NEU portal. */
    private static final String MY_NEU_URL = "https://me.northeastern.edu";

    @Test(description = "Scenario 1: download the latest unofficial transcript from the NEU Student Hub")
    public void downloadLatestTranscript() {
        // ---- Load data-driven inputs from Excel (no hardcoded values) ----
        List<Map<String, String>> rows = ExcelReader.getSheetData(DATA_FILE, SHEET);
        Assert.assertFalse(rows.isEmpty(),
                "No data rows found in sheet '" + SHEET + "' of " + DATA_FILE);

        Map<String, String> data = rows.get(0);
        Map<String, String> cred = loginCredentials();
        String username = cred.get("Username");
        String password = cred.get("Password");
        String transcriptLevel = data.get("TranscriptLevel");
        String transcriptType = data.get("TranscriptType");

        TranscriptPage transcriptPage = new TranscriptPage(driver);

        // (a) Log in to My NEU using the shared BaseTest login()/handleDuo().
        ScreenshotUtil.capture(driver, SCENARIO, "step-a-login-before");
        loginOnce(MY_NEU_URL, username, password); // logs in once for the whole suite; handleDuo() inside
        ScreenshotUtil.capture(driver, SCENARIO, "step-a-login-after");

        // (b) Launch the Student Hub portal.
        ScreenshotUtil.capture(driver, SCENARIO, "step-b-studenthub-before");
        transcriptPage.launchStudentHub();
        ScreenshotUtil.capture(driver, SCENARIO, "step-b-studenthub-after");

        // (c) Click the "Resources" tab.
        ScreenshotUtil.capture(driver, SCENARIO, "step-c-resources-before");
        transcriptPage.clickResourcesTab();
        ScreenshotUtil.capture(driver, SCENARIO, "step-c-resources-after");

        // (d) Go to "Academics, Classes & Registration".
        ScreenshotUtil.capture(driver, SCENARIO, "step-d-academics-before");
        transcriptPage.clickAcademicsClassesRegistration();
        ScreenshotUtil.capture(driver, SCENARIO, "step-d-academics-after");

        // (e) Go to "Unofficial Transcript" (opens Banner in a new tab).
        ScreenshotUtil.capture(driver, SCENARIO, "step-e-unofficial-transcript-before");
        transcriptPage.clickUnofficialTranscript();
        // Banner has its own myNortheastern login (short username) + possibly a 2nd Duo.
        String shortUsername = username.contains("@") ? username.substring(0, username.indexOf('@')) : username;
        transcriptPage.completeTranscriptLogin(shortUsername, password);
        ScreenshotUtil.capture(driver, SCENARIO, "step-e-unofficial-transcript-after");

        // (f) Select Transcript Level + Type (data-driven) and Submit.
        ScreenshotUtil.capture(driver, SCENARIO, "step-f-select-submit-before");
        transcriptPage.selectTranscriptLevel(transcriptLevel);   // e.g. "Graduate"
        transcriptPage.selectTranscriptType(transcriptType);     // e.g. "Audit Transcript"
        transcriptPage.submitTranscriptRequest();
        ScreenshotUtil.capture(driver, SCENARIO, "step-f-select-submit-after");

        // ---- Assertions: the transcript rendered and no error banner appeared ----
        // (verified before printing so a failed request never proceeds to print).
        boolean transcriptLoaded = transcriptPage.isTranscriptLoaded();
        boolean errorPresent = transcriptPage.isErrorBannerPresent();

        // Feed the HTML report's Expected/Actual columns BEFORE asserting, so the
        // report is populated even if an assertion below fails.
        TestReporter.record(
                "Unofficial transcript page displayed with no error banner",
                "transcriptDisplayed=" + transcriptLoaded + ", errorBannerPresent=" + errorPresent);

        Assert.assertTrue(transcriptLoaded,
                "Transcript page did not load after submitting the request");
        Assert.assertFalse(errorPresent,
                "An error banner appeared before printing the transcript");

        // (g) Save the transcript as a PDF via Chrome DevTools (no manual dialog).
        ScreenshotUtil.capture(driver, SCENARIO, "step-g-print-before");
        Path pdf = Paths.get(OUTPUT_DIR, "Scenario1_Transcript.pdf");
        transcriptPage.triggerPrintToPdf(pdf);
        Assert.assertTrue(Files.exists(pdf) && sizeSafe(pdf) > 1000,
                "Transcript PDF was not created at " + pdf.toAbsolutePath());
        ScreenshotUtil.capture(driver, SCENARIO, "step-g-print-after");
    }

    private static long sizeSafe(Path p) {
        try {
            return Files.size(p);
        } catch (java.io.IOException e) {
            return 0;
        }
    }
}
