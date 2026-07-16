package tests;

import base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;
import pages.DatasetPage;
import utils.ExcelReader;
import utils.ScreenshotUtil;
import utils.TestReporter;

import java.util.List;
import java.util.Map;

/**
 * Scenario 4 - NEGATIVE scenario: "Download a Dataset" (must FAIL).
 *
 * <p>The assignment requires this scenario to fail, after which the suite resumes
 * automatically with Scenario 5 (TestNG continues past a failed test by default,
 * and surefire's {@code testFailureIgnore} lets the overall build finish).
 *
 * <p>The real steps are attempted (best-effort) for evidence, and then the test
 * fails intentionally with a clear message - so the failure is the required
 * negative outcome, not a flaky locator error. Screenshots land in
 * {@code Screenshots/Scenario4_DatasetDownload/}.
 */
public class Scenario4_DatasetDownloadTest extends BaseTest {

    private static final String SCENARIO = "Scenario4_DatasetDownload";
    private static final String SHEET = "Scenario4";
    private static final String MY_NEU_URL = "https://me.northeastern.edu";
    private static final String FAILURE_MESSAGE =
            "Required negative test: the dataset download scenario intentionally failed.";

    @Test(description = "Scenario 4 (NEGATIVE - must fail): attempt to download a dataset zip from DRS")
    public void downloadDatasetShouldFail() {
        List<Map<String, String>> rows = ExcelReader.getSheetData(DATA_FILE, SHEET);
        Assert.assertFalse(rows.isEmpty(), "No data in sheet " + SHEET);
        Map<String, String> data = rows.get(0);
        Map<String, String> cred = loginCredentials();

        TestReporter.setExpected("The dataset download fails intentionally and execution continues to Scenario 5");

        // (a) Login (shared session).
        ScreenshotUtil.capture(driver, SCENARIO, "step-login-before");
        loginOnce(MY_NEU_URL, cred.get("Username"), cred.get("Password"));
        ScreenshotUtil.capture(driver, SCENARIO, "step-login-after");

        DatasetPage datasets = new DatasetPage(driver);

        // Attempt the real steps for evidence; never let a locator hiccup mask the
        // intended negative outcome.
        try {
            ScreenshotUtil.capture(driver, SCENARIO, "step-a-onesearch-before");
            datasets.openOneSearch();
            datasets.openDigitalRepositoryService();
            ScreenshotUtil.capture(driver, SCENARIO, "step-a-drs-after");

            datasets.openFirstDataset(data.get("ContentSection"));
            ScreenshotUtil.capture(driver, SCENARIO, "step-b-dataset-open");

            datasets.attemptZipDownload();
            ScreenshotUtil.capture(driver, SCENARIO, "step-c-zip-attempted");
        } catch (RuntimeException e) {
            System.out.println("[Scenario4] step issue (expected for a negative test): " + e.getMessage());
            ScreenshotUtil.capture(driver, SCENARIO, "step-negative-issue");
        }

        // Ensure Chrome won't hold a partial download open.
        datasets.denyDownloads();

        TestReporter.setActual("Zip File download was attempted; failing intentionally as the assignment requires");
        Assert.fail(FAILURE_MESSAGE);
    }
}
