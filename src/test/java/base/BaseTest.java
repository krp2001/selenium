package base;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.annotations.AfterSuite;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Optional;
import org.testng.annotations.Parameters;

import utils.ExcelReader;

import java.io.File;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared base class for all five test scenarios.
 *
 * <p><b>Single shared browser session.</b> The assignment allows the tester to
 * press Enter only once for Duo 2FA across the whole run, and requires the five
 * scenarios to run back-to-back automatically. To honour both, the browser and
 * login are shared: the {@link WebDriver} is {@code static} and created once (on
 * the first scenario), login happens once via {@link #loginOnce(String, String,
 * String)}, and the browser is closed once at the end in {@link #quitAll()}.
 * Because Northeastern uses Microsoft SSO, logging in once authenticates every
 * NEU app the later scenarios visit (Canvas, Banner, etc.) with no extra Duo.
 *
 * <p>This intentionally departs from the reference doc's per-class
 * {@code @BeforeClass}/{@code @AfterClass} browser pattern - that would open a
 * fresh browser (and a new Duo prompt) for every scenario, which the assignment
 * forbids. Everything else still follows the doc: a {@code driver} field that
 * scenarios use directly, Page Object Model, explicit waits, WebDriverManager.
 *
 * <p>Chrome is configured to auto-save print output as a PDF (kiosk printing) so
 * Scenario 1's "Print Page &rarr; Save as PDF" step needs no manual click.
 */
public class BaseTest {

    /** Shared across all scenarios so the login/session is reused (single Duo). */
    protected static WebDriver driver;

    /** Guards login so it only happens once for the whole suite. */
    private static boolean loggedIn = false;

    /** Folder where printed transcript PDFs (and downloads) are saved. */
    public static final String OUTPUT_DIR =
            System.getProperty("user.dir") + File.separator + "output-pdfs";

    protected static final int DEFAULT_TIMEOUT_SECONDS = 15;

    /**
     * How long to wait for Duo 2FA. Generous, because a human approves the push
     * (the one manual step the assignment permits).
     */
    protected static final int DUO_TIMEOUT_SECONDS = 120;

    @BeforeClass(alwaysRun = true)
    @Parameters("browser")
    public void setUp(@Optional("chrome") String browser) {
        // Shared session: only the first scenario opens the browser.
        if (driver != null) {
            return;
        }

        if (browser.equalsIgnoreCase("firefox")) {
            WebDriverManager.firefoxdriver().setup();
            driver = new FirefoxDriver();
        } else {
            WebDriverManager.chromedriver().setup();
            driver = new ChromeDriver(buildChromeOptions());
        }
        driver.manage().window().maximize();
        // Explicit waits only. An implicit wait makes every "element not found" check
        // block for its full duration, which is the main cause of slow runs (locator
        // helpers try several candidates). The click/find helpers wait explicitly.
        driver.manage().timeouts().implicitlyWait(Duration.ZERO);
    }

    /**
     * Chrome options that make {@code window.print()} / a page's Print button save
     * straight to a PDF file (no native dialog), so the run needs no manual click.
     */
    private ChromeOptions buildChromeOptions() {
        new File(OUTPUT_DIR).mkdirs();

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--start-maximized");
        options.addArguments("--remote-allow-origins=*");
        options.addArguments("--kiosk-printing"); // auto-confirm the print dialog

        Map<String, Object> prefs = new HashMap<>();
        // Default the print destination to "Save as PDF".
        prefs.put("printing.print_preview_sticky_settings.appState",
                "{\"recentDestinations\":[{\"id\":\"Save as PDF\",\"origin\":\"local\",\"account\":\"\"}],"
                        + "\"selectedDestinationId\":\"Save as PDF\",\"version\":2}");
        prefs.put("savefile.default_directory", OUTPUT_DIR);
        prefs.put("download.default_directory", OUTPUT_DIR);
        options.setExperimentalOption("prefs", prefs);

        return options;
    }

    @AfterSuite(alwaysRun = true)
    public void quitAll() {
        if (driver != null) {
            driver.quit();
            driver = null;
            loggedIn = false;
        }
    }

    /** All scenarios and page objects access the shared driver through this. */
    public WebDriver getDriver() {
        return driver;
    }

    /** Path to the shared test-data workbook. */
    public static final String DATA_FILE = "src/test/resources/testdata/testdata.xlsx";

    /**
     * Reads the shared NEU credentials from the {@code Login} sheet (filled once).
     * Kept separate from per-scenario data so regenerating scenario sheets never
     * wipes the login.
     *
     * @return the first row of the Login sheet (keys {@code Username}, {@code Password})
     */
    protected Map<String, String> loginCredentials() {
        List<Map<String, String>> rows = ExcelReader.getSheetData(DATA_FILE, "Login");
        if (rows.isEmpty()) {
            throw new IllegalStateException("The 'Login' sheet in testdata.xlsx has no data row.");
        }
        Map<String, String> row = rows.get(0);
        // Support an encrypted password (enc:...) - decrypted via NEU_CIPHER_KEY;
        // plain text passes through unchanged.
        row.put("Password", utils.CredentialCipher.resolve(row.get("Password")));
        return row;
    }

    /**
     * Logs in exactly once for the whole suite. The first scenario triggers the
     * Microsoft SSO + Duo flow; later scenarios call this and it returns
     * immediately because the session is already authenticated.
     *
     * @param loginUrl entry URL that redirects to Microsoft sign-in
     * @param username NEU email / username (data-driven from Excel)
     * @param password password (data-driven from Excel)
     */
    protected void loginOnce(String loginUrl, String username, String password) {
        if (loggedIn) {
            return;
        }
        login(loginUrl, username, password);
        loggedIn = true;
    }

    /**
     * Logs in through NEU's Microsoft (Azure AD) SSO, then hands off to
     * {@link #handleDuo()}. Two screens: email + Next, then password + Sign in.
     * The ids ({@code i0116}, {@code i0118}, {@code idSIButton9}) are Microsoft's
     * standard sign-in ids, confirmed against the NEU tenant.
     */
    protected void login(String loginUrl, String username, String password) {
        // Fail fast with a clear message if the Login sheet wasn't filled/saved.
        if (username == null || username.trim().isEmpty() || username.startsWith("YOUR_")
                || password == null || password.startsWith("YOUR_")) {
            throw new IllegalStateException("NEU credentials are not set. Open "
                    + "src/test/resources/testdata/testdata.xlsx -> the 'Login' sheet, enter your NEU email "
                    + "and password, SAVE, and CLOSE Excel, then run again. (username read: '" + username + "')");
        }

        driver.get(loginUrl);
        // Use a generous wait - the Microsoft redirect + password page can be slow.
        WebDriverWait loginWait = new WebDriverWait(driver, Duration.ofSeconds(40));

        // ---- Screen 1: email / username ----
        loginWait.until(ExpectedConditions.visibilityOfElementLocated(By.id("i0116"))).sendKeys(username);
        loginWait.until(ExpectedConditions.elementToBeClickable(By.id("idSIButton9"))).click(); // "Next"

        // ---- Screen 2: password ----
        try {
            loginWait.until(ExpectedConditions.visibilityOfElementLocated(By.id("i0118"))).sendKeys(password);
        } catch (TimeoutException e) {
            System.out.println("[login] Password field (i0118) did not appear after entering the username.");
            System.out.println("[login] Current URL : " + driver.getCurrentUrl());
            System.out.println("[login] Page text   : " + pageTextSnippet());
            System.out.println("[login] --> If the page says the account/username is wrong, fix the 'Login' "
                    + "sheet. If it's a different-looking password page, tell Claude this URL + text.");
            throw e;
        }
        loginWait.until(ExpectedConditions.elementToBeClickable(By.id("idSIButton9"))).click(); // "Sign in"

        // ---- Duo 2FA + "Stay signed in?" ----
        handleDuo();
    }

    /** First 300 chars of the visible page text (for login diagnostics). */
    private String pageTextSnippet() {
        try {
            String text = driver.findElement(By.tagName("body")).getText().replaceAll("\\s+", " ").trim();
            return text.length() > 300 ? text.substring(0, 300) : text;
        } catch (RuntimeException e) {
            return "(page text unavailable)";
        }
    }

    /**
     * Waits for Duo 2FA to complete, dismisses Microsoft's "Stay signed in?"
     * prompt if it appears, then confirms we're back on a Northeastern page.
     * The tester approves the Duo push once (the only permitted manual step).
     * All waits are best-effort and never hard-fail.
     *
     * <p><b>Note:</b> confirm this Microsoft &rarr; Duo &rarr; "Stay signed in?"
     * order on a live run; it can vary by tenant.
     */
    protected void handleDuo() {
        WebDriverWait longWait = new WebDriverWait(driver, Duration.ofSeconds(DUO_TIMEOUT_SECONDS));

        try {
            longWait.until(ExpectedConditions.invisibilityOfElementLocated(By.id("i0118")));
            longWait.until(ExpectedConditions.elementToBeClickable(By.id("idSIButton9"))).click(); // "Yes"
        } catch (TimeoutException e) {
            // "Stay signed in?" may be disabled for the tenant; not fatal.
        }

        try {
            longWait.until(d -> !d.getCurrentUrl().toLowerCase().contains("login.microsoftonline.com"));
        } catch (TimeoutException e) {
            System.out.println("[BaseTest] handleDuo: still on Microsoft login after wait - check the 2FA step.");
        }
    }
}
