package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chromium.ChromiumDriver;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Page Object for Scenario 4 - the NEGATIVE scenario: attempting a dataset
 * download from the NEU Digital Repository Service. Per the assignment this
 * scenario is expected to FAIL, after which the suite resumes with Scenario 5.
 *
 * <p>Flow (verified locators/labels): OneSearch &rarr; Digital Repository Service
 * &rarr; Datasets &rarr; open a dataset &rarr; click "Zip File". Downloads are
 * denied via Chrome DevTools first, so a partial download can't block the browser
 * from quitting at the end of the run.
 */
public class DatasetPage extends BasePage {

    public static final String ONESEARCH_URL =
            "https://onesearch.library.northeastern.edu/discovery/search?vid=01NEU_INST:NU&lang=en";

    public DatasetPage(WebDriver driver) {
        super(driver);
    }

    /** (a) Opens OneSearch. */
    public void openOneSearch() {
        driver.get(ONESEARCH_URL);
    }

    /** (a) Clicks "Digital Repository Service" (may open a new tab). */
    public void openDigitalRepositoryService() {
        Set<String> before = driver.getWindowHandles();
        clickText("Digital Repository Service");
        switchToNewWindowIfOpened(before);
    }

    /** (b) Opens the "Datasets" featured content, then the first dataset. */
    public void openFirstDataset(String datasetsLabel) {
        clickText(datasetsLabel);
        clickFirst(
                By.cssSelector("a[href*='/datasets/']"),
                By.xpath("(//main//a[contains(@href,'dataset')])[1]"),
                By.xpath("(//a[contains(@href,'dataset')])[1]"));
    }

    /** (c) Attempts the "Zip File" download (best-effort; the scenario fails by design). */
    public void attemptZipDownload() {
        denyDownloads();
        clickTextIfPresent("Zip File");
    }

    /** Tells Chrome (via CDP) to refuse downloads so no partial file blocks shutdown. */
    public void denyDownloads() {
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("behavior", "deny");
            ((ChromiumDriver) driver).executeCdpCommand("Page.setDownloadBehavior", params);
        } catch (RuntimeException ignored) {
            // Non-fatal: the negative scenario still fails as required.
        }
    }
}
