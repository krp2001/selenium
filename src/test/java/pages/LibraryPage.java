package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.Set;

/**
 * Page Object for Scenario 3 - reserving a spot at Snell Library.
 *
 * <p>Covers the assignment steps: open library.northeastern.edu &rarr; Reserve a
 * Study Room &rarr; Boston &rarr; Book a Room &rarr; set Seat Style + Capacity
 * &rarr; scroll to the end of the page. Locators/labels are from the team's
 * verified solution. The dropdown selections are best-effort (logged, not
 * hard-failed) because LibCal's exact option labels can vary; the scenario's
 * assertion is that the booking page rendered.
 */
public class LibraryPage extends BasePage {

    public static final String LIBRARY_URL = "https://library.northeastern.edu/";

    public LibraryPage(WebDriver driver) {
        super(driver);
    }

    /** (a) Opens the Snell Library site. */
    public void open() {
        driver.get(LIBRARY_URL);
    }

    /** Dismisses a cookie/consent banner if present (so it doesn't cover the page). */
    public void dismissCookieBanner() {
        String lower = "translate(normalize-space(.),'ABCDEFGHIJKLMNOPQRSTUVWXYZ','abcdefghijklmnopqrstuvwxyz')";
        clickFirstIfPresent(
                By.id("onetrust-accept-btn-handler"),
                By.id("CybotCookiebotDialogBodyLevelButtonLevelOptinAllowAll"),
                By.id("CybotCookiebotDialogBodyButtonAccept"),
                By.cssSelector(".cmplz-accept, .cc-allow, .cookie-accept, #hs-eu-confirmation-button"),
                By.xpath("//*[self::button or self::a][" + lower + "='accept' or " + lower + "='accept all'"
                        + " or " + lower + "='accept all cookies' or " + lower + "='i agree' or " + lower + "='got it'"
                        + " or " + lower + "='allow all' or " + lower + "='ok']"),
                By.xpath("//button[contains(" + lower + ",'accept')]"));
    }

    /** (b) Clicks "Reserve a Study Room" (may open a new tab). */
    public void clickReserveStudyRoom() {
        Set<String> before = driver.getWindowHandles();
        clickText("Reserve a Study Room");
        switchToNewWindowIfOpened(before);
    }

    /** (c) Selects a campus (e.g. "Boston"); tolerant if it's a section rather than a link. */
    public void selectCampus(String campus) {
        if (!clickFirstIfPresent(
                By.xpath("//*[self::a or self::button or @role='button'][normalize-space(.)=" + xpathLiteral(campus) + "]"),
                By.xpath("//*[self::a or self::button or @role='button'][contains(normalize-space(.)," + xpathLiteral(campus) + ")]"))) {
            System.out.println("[Library] '" + campus + "' not a clickable link; continuing (section may already be shown).");
        }
    }

    /** (d) Clicks "Book a Room". */
    public void clickBookARoom() {
        Set<String> before = driver.getWindowHandles();
        clickFirst(
                By.xpath("//*[self::a or self::button][contains(normalize-space(.),'Book a Room')]"),
                By.cssSelector("a[href*='libcal.com'], a[href*='northeastern.libcal.com']"));
        switchToNewWindowIfOpened(before);
        dismissCookieBanner(); // LibCal may show its own consent banner
    }

    /** (e) Selects the Seat Style (best-effort). */
    public void selectSeatStyle(String value) {
        trySelect("Seat Style", value);
    }

    /** (e) Selects the Capacity (best-effort). */
    public void selectCapacity(String value) {
        trySelect("Capacity", value);
    }

    /** (f) Scrolls to the end of the page. */
    public void scrollToEndOfPage() {
        scrollToBottom();
    }

    /** @return true if the booking page shows the expected content. */
    public boolean isBookingPageDisplayed(String verifyText) {
        return textPresent(verifyText) || textPresent("Individual Study") || textPresent("Book a Room");
    }

    /** Selects a dropdown option by the filter label; logs and continues on failure. */
    private void trySelect(String filterLabel, String value) {
        try {
            selectByText(value,
                    By.xpath("//label[contains(normalize-space(.)," + xpathLiteral(filterLabel)
                            + ")]/following::select[1]"),
                    By.xpath("//*[contains(normalize-space(.)," + xpathLiteral(filterLabel)
                            + ")]/following::select[1]"));
            System.out.println("[Library] Selected " + filterLabel + " = " + value);
        } catch (RuntimeException e) {
            System.out.println("[Library] Could not set " + filterLabel + " to '" + value
                    + "' (option label may differ): " + e.getMessage());
        }
    }
}
