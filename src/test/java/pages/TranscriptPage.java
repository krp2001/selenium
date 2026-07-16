package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chromium.ChromiumDriver;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Page Object for the NEU "Unofficial Transcript" flow (Scenario 1).
 *
 * <p>Verified against the live portal. Key facts that drive this class:
 * <ul>
 *   <li>Student Hub nav (Resources / Academics / Unofficial Transcript) uses the
 *       ids/link-texts confirmed via the LocatorDumper.</li>
 *   <li>"Unofficial Transcript" opens Banner Self-Service in a <b>new tab</b>,
 *       which has its OWN login - the <i>myNortheastern</i> IdP (short username,
 *       not the email) - and can trigger a second Duo push.</li>
 *   <li>The transcript page's Level/Type pickers are <b>select2</b> widgets inside
 *       {@code #transcriptLevelSelection} / {@code #transcriptTypeSelection}; the
 *       load signal is {@code id=transcriptLevelDropdown}.</li>
 *   <li>The PDF is produced with Chrome DevTools {@code Page.printToPDF} (real
 *       file, no native dialog).</li>
 * </ul>
 */
public class TranscriptPage extends BasePage {

    private static final String STUDENT_HUB_URL = "https://student.me.northeastern.edu/";

    /** Wait for the Banner transcript to load, incl. the 2nd login + any 2nd Duo. */
    private static final int TRANSCRIPT_LOAD_TIMEOUT_SECONDS = 150;

    // (c) Resources tab  [VERIFIED]
    @FindBy(linkText = "Resources")
    private WebElement resourcesTab;

    // (d) Academics, Classes & Registration  [VERIFIED]
    @FindBy(id = "resource-tab-Academics,_Classes_&_Registration")
    private WebElement academicsClassesRegistration;

    // (e) Unofficial Transcript link  [VERIFIED]
    @FindBy(linkText = "Unofficial Transcript")
    private WebElement unofficialTranscriptLink;

    public TranscriptPage(WebDriver driver) {
        super(driver);
        PageFactory.initElements(driver, this);
    }

    /** (b) Launches the Student Hub. */
    public void launchStudentHub() {
        driver.get(STUDENT_HUB_URL);
    }

    /** (c) Clicks the "Resources" tab. */
    public void clickResourcesTab() {
        clickElement(resourcesTab);
    }

    /** (d) Opens "Academics, Classes & Registration". */
    public void clickAcademicsClassesRegistration() {
        clickElement(academicsClassesRegistration);
    }

    /** (e) Opens "Unofficial Transcript" (new tab) and switches to it. */
    public void clickUnofficialTranscript() {
        String original = driver.getWindowHandle();
        int before = driver.getWindowHandles().size();
        clickElement(unofficialTranscriptLink);
        wait.until(d -> d.getWindowHandles().size() > before);
        for (String handle : driver.getWindowHandles()) {
            if (!handle.equals(original)) {
                driver.switchTo().window(handle);
                break;
            }
        }
    }

    /**
     * Completes the Banner (myNortheastern) second login if its form appears, then
     * waits for the transcript page to render. The IdP wants the <b>short</b>
     * username (the part before {@code @northeastern.edu}). A second Duo push may
     * appear here - approve it on your phone; the method waits for it.
     *
     * @param shortUsername username without the @domain
     * @param password      NEU password
     */
    // Username field candidates on the myNortheastern IdP (specific ones first).
    private static final By[] USERNAME_LOCATORS = {
            By.id("username"),
            By.name("j_username"),
            By.name("username"),
            By.cssSelector("input[autocomplete='username']"),
            By.cssSelector("input[type='email']"),
            By.cssSelector("input[type='text']") // last resort
    };
    private static final By[] PASSWORD_LOCATORS = {
            By.id("password"),
            By.name("j_password"),
            By.name("password"),
            By.cssSelector("input[type='password']")
    };

    public void completeTranscriptLogin(String shortUsername, String password) {
        // The redirect into the Banner IdP can take a while, so wait up to 60s for
        // either the transcript to load OR a login field to appear. Use the specific
        // username locators here (not the bare text-input fallback) so an
        // intermediate redirect page can't be mistaken for the login form.
        By[] specificUser = java.util.Arrays.copyOf(USERNAME_LOCATORS, USERNAME_LOCATORS.length - 1);
        try {
            new WebDriverWait(driver, Duration.ofSeconds(60)).until(d ->
                    isPresent(By.id("transcriptLevelDropdown")) || firstVisible(specificUser) != null);
        } catch (RuntimeException ignore) {
            // fall through; the long wait below still applies
        }

        if (isPresent(By.id("transcriptLevelDropdown"))) {
            return; // already on the transcript page
        }

        WebElement userField = firstVisible(USERNAME_LOCATORS);
        System.out.println("[Transcript] second-login URL: " + driver.getCurrentUrl()
                + " | username field found: " + (userField != null));
        if (userField != null) {
            robustType(userField, shortUsername);
            WebElement passField = firstVisible(PASSWORD_LOCATORS);
            if (passField != null) {
                robustType(passField, password);
            }
            clickFirst(
                    By.name("_eventId_proceed"),
                    By.cssSelector("button[type='submit']"),
                    By.cssSelector("input[type='submit']"),
                    By.xpath("//*[self::button or self::input[@type='submit']]"
                            + "[contains(.,'Login') or contains(.,'Log In') or contains(.,'Sign in') or @value='Login']"),
                    By.cssSelector("button.btn, button.form-button"));
        } else {
            System.out.println(">>> Could not find the Banner login field automatically. "
                    + "If you see a login page, type it manually this once and tell Claude the field id.");
        }

        System.out.println(">>> If a second Duo prompt appears for the transcript, approve it on your phone.");
        // Wait (long) for the transcript app to render its Level dropdown.
        new WebDriverWait(driver, Duration.ofSeconds(TRANSCRIPT_LOAD_TIMEOUT_SECONDS))
                .until(d -> isPresent(By.id("transcriptLevelDropdown")));
    }

    /** (f) Selects the Transcript Level (select2), e.g. "Graduate". */
    public void selectTranscriptLevel(String level) {
        selectBannerOption("transcriptLevelSelection", level);
    }

    /** (f) Selects the Transcript Type (select2), e.g. "Audit Transcript". */
    public void selectTranscriptType(String type) {
        selectBannerOption("transcriptTypeSelection", type);
    }

    /**
     * Opens a Banner select2 dropdown by its container id and clicks the option.
     * Exact text is matched first so "Graduate" never matches "Undergraduate".
     */
    private void selectBannerOption(String containerId, String optionText) {
        clickFirst(
                By.cssSelector("#" + containerId + " a.select2-choice"),
                By.cssSelector("#" + containerId + " a.ui-select-match"),
                By.cssSelector("#" + containerId + " .select2-choice"),
                By.id(containerId));
        clickFirst(
                By.xpath("//*[contains(@class,'ui-select-choices-row') and normalize-space(.)='" + optionText + "']"),
                By.xpath("//*[contains(@class,'select2-result-label') and normalize-space(.)='" + optionText + "']"),
                By.xpath("//*[@role='option'][normalize-space(.)='" + optionText + "']"),
                By.xpath("//*[contains(@class,'ui-select-choices-row') and contains(normalize-space(.),'" + optionText + "')]"));
        sleepQuietly(1200); // let a dependent dropdown (Type) repopulate after Level changes
    }

    /** (f) Clicks Submit if Banner shows one (some sessions render immediately). */
    public void submitTranscriptRequest() {
        clickFirstIfPresent(
                By.id("submitButton"),
                By.xpath("//button[normalize-space(.)='Submit']"),
                By.cssSelector("button[type='submit']"));
    }

    /**
     * (g) Saves the currently-rendered transcript as a PDF using Chrome DevTools
     * {@code Page.printToPDF} - a real file, no native print dialog, no manual click.
     *
     * @param destination where to write the PDF
     */
    public void triggerPrintToPdf(Path destination) {
        try {
            Files.createDirectories(destination.toAbsolutePath().getParent());
            Map<String, Object> options = new HashMap<>();
            options.put("printBackground", true);
            options.put("preferCSSPageSize", true);
            Map<String, Object> result =
                    ((ChromiumDriver) driver).executeCdpCommand("Page.printToPDF", options);
            byte[] pdf = Base64.getDecoder().decode(String.valueOf(result.get("data")));
            Files.write(destination, pdf);
        } catch (Exception e) {
            throw new RuntimeException("Failed to save transcript PDF: " + e.getMessage(), e);
        }
    }

    /**
     * Types into a federated-login field reliably: waits for it to be clickable and
     * uses normal typing; if that hits an ElementNotInteractable (or the value
     * doesn't stick), falls back to setting the value via JavaScript + input/change
     * events. This hardens the flaky Banner IdP fields.
     */
    private void robustType(WebElement field, String text) {
        try {
            scrollIntoView(field);
            wait.until(ExpectedConditions.elementToBeClickable(field));
            field.click();
            field.clear();
            field.sendKeys(text);
            String value = field.getAttribute("value");
            if (value == null || value.isEmpty()) {
                jsSetValue(field, text);
            }
        } catch (RuntimeException e) {
            jsSetValue(field, text);
        }
    }

    private void jsSetValue(WebElement field, String text) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].focus();"
                        + "arguments[0].value=arguments[1];"
                        + "arguments[0].dispatchEvent(new Event('input',{bubbles:true}));"
                        + "arguments[0].dispatchEvent(new Event('change',{bubbles:true}));",
                field, text);
    }

    /** @return true once the transcript page has rendered. */
    public boolean isTranscriptLoaded() {
        return isPresent(By.id("transcriptLevelDropdown"))
                || isPresent(By.xpath("//*[contains(.,'Student Information')]"));
    }

    /**
     * @return true only if a <b>visible, non-empty</b> error banner is shown.
     *         Banner keeps empty/hidden alert containers in the DOM, so presence
     *         alone is not enough - we require it to be displayed with real text.
     */
    public boolean isErrorBannerPresent() {
        for (WebElement e : driver.findElements(By.cssSelector(".error, .alert-danger, .errortext"))) {
            try {
                if (e.isDisplayed() && !e.getText().trim().isEmpty()) {
                    return true;
                }
            } catch (RuntimeException ignore) {
                // stale/hidden; keep checking
            }
        }
        return false;
    }

    // (shared helpers isPresent/firstVisible/typeInto/clickFirst/clickFirstIfPresent/
    //  sleepQuietly now live in BasePage.)
}
