package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.List;
import java.util.Set;

/**
 * Page Object for Scenario 5 - updating the Academic Calendar.
 *
 * <p>Flow: Student Hub &rarr; Resources &rarr; Academics, Classes &amp;
 * Registration &rarr; Academic Calendar &rarr; (Registrar) Academic Calendar
 * &rarr; uncheck one calendar &rarr; verify "Add to My Calendar" is displayed.
 *
 * <p>The registrar calendar is a Trumba widget living inside (sometimes nested)
 * iframes, so this ports the verified frame-hunting logic from the team's
 * solution: it finds the frame that actually has a selected checkbox, unchecks
 * one, and searches the current + nested frames for the final button.
 */
public class AcademicCalendarPage extends BasePage {

    public static final String STUDENT_HUB_URL = "https://student.me.northeastern.edu/";
    private static final String ADD_TO_CALENDAR = "Add to My Calendar";

    private String uncheckedName = "selected academic calendar";

    public AcademicCalendarPage(WebDriver driver) {
        super(driver);
    }

    /** (a) Launches the Student Hub. */
    public void launchStudentHub() {
        driver.get(STUDENT_HUB_URL);
    }

    /** (a) Clicks the Resources tab. */
    public void clickResources() {
        clickText("Resources");
    }

    /** (b) Opens "Academics, Classes & Registration". */
    public void clickAcademicsClassesRegistration() {
        clickText("Academics, Classes & Registration");
    }

    /** (c) Clicks "Academic Calendar" in the Student Hub (may open a new tab). */
    public void clickAcademicCalendar() {
        Set<String> before = driver.getWindowHandles();
        clickText("Academic Calendar");
        switchToNewWindowIfOpened(before);
    }

    /** (d) Opens the Registrar's Academic Calendar (may open a new tab). */
    public void clickRegistrarAcademicCalendar() {
        Set<String> before = driver.getWindowHandles();
        clickFirst(
                By.cssSelector("a[href*='/article/academic-calendar']"),
                By.xpath("//*[normalize-space(.)='Academic Calendar']/ancestor-or-self::a[1]"),
                By.xpath("//a[contains(normalize-space(.),'Academic Calendar')]"));
        switchToNewWindowIfOpened(before);
    }

    /** (e) Focuses the calendar-controls frame and scrolls to the calendars. */
    public void navigateToCalendarControls() {
        focusFrameWithCalendarControls();
        scrollToBottom();
    }

    /**
     * (f) Unchecks one currently-selected calendar checkbox.
     * @return a readable name of the calendar that was unchecked
     */
    public String uncheckOneCheckbox() {
        focusFrameWithCalendarControls();
        WebElement checkbox = firstSelectedCheckbox();
        scrollIntoView(checkbox);
        uncheckedName = calendarNameFor(checkbox);

        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", checkbox);

        boolean stillChecked;
        try {
            stillChecked = checkbox.isSelected() || "true".equals(checkbox.getAttribute("aria-checked"));
        } catch (StaleElementReferenceException stale) {
            stillChecked = false; // widget re-rendered on toggle => state changed
        }
        if (stillChecked) {
            throw new IllegalStateException("Calendar checkbox remained selected after being unchecked");
        }
        return uncheckedName;
    }

    /** (g) @return true if "Add to My Calendar" is displayed (searches nested frames). */
    public boolean isAddToMyCalendarDisplayed() {
        driver.switchTo().defaultContent();
        scrollToBottom();
        boolean found = textVisibleInCurrentOrNestedFrames(ADD_TO_CALENDAR, 5);
        driver.switchTo().defaultContent();
        return found;
    }

    // ---- frame + checkbox helpers (ported from the verified solution) ----

    private void focusFrameWithCalendarControls() {
        for (int attempt = 0; attempt < 30; attempt++) {
            driver.switchTo().defaultContent();
            if (hasSelectedCheckbox()) {
                return;
            }
            for (WebElement frame : driver.findElements(By.tagName("iframe"))) {
                driver.switchTo().defaultContent();
                if (!enterFrame(frame)) {
                    continue;
                }
                if (hasSelectedCheckbox()) {
                    return;
                }
                for (WebElement nested : driver.findElements(By.tagName("iframe"))) {
                    if (enterFrame(nested)) {
                        if (hasSelectedCheckbox()) {
                            return;
                        }
                        driver.switchTo().parentFrame();
                    }
                }
            }
            sleepQuietly(1000);
        }
        driver.switchTo().defaultContent();
        throw new IllegalStateException("The registrar calendar controls (checkboxes) never became available.");
    }

    private boolean enterFrame(WebElement frame) {
        try {
            driver.switchTo().frame(frame);
            return true;
        } catch (RuntimeException exception) {
            return false; // cross-origin or detached
        }
    }

    private boolean hasSelectedCheckbox() {
        boolean real = driver.findElements(By.cssSelector("input[type='checkbox']")).stream()
                .anyMatch(box -> {
                    try {
                        return box.isSelected();
                    } catch (RuntimeException e) {
                        return false;
                    }
                });
        boolean aria = !driver.findElements(By.cssSelector("[role='checkbox'][aria-checked='true']")).isEmpty();
        return real || aria;
    }

    private WebElement firstSelectedCheckbox() {
        for (WebElement box : driver.findElements(By.cssSelector("input[type='checkbox']"))) {
            try {
                if (box.isDisplayed() && box.isSelected()) {
                    return box;
                }
            } catch (RuntimeException ignore) {
                // try next
            }
        }
        for (WebElement box : driver.findElements(By.cssSelector("[role='checkbox'][aria-checked='true']"))) {
            try {
                if (box.isDisplayed()) {
                    return box;
                }
            } catch (RuntimeException ignore) {
                // try next
            }
        }
        throw new IllegalStateException("No selected calendar checkbox was found to uncheck.");
    }

    private String calendarNameFor(WebElement checkbox) {
        String label = firstNonBlank(
                checkbox.getAttribute("aria-label"),
                checkbox.getAttribute("title"),
                checkbox.getAttribute("value"));
        if (label == null) {
            return "selected academic calendar";
        }
        return label.replaceFirst("(?i)^include only events from\\s+", "").replaceAll("\\s+", " ").trim();
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) {
                return value.trim();
            }
        }
        return null;
    }

    private boolean textVisibleInCurrentOrNestedFrames(String text, int remainingDepth) {
        if (textVisibleInCurrentFrame(text)) {
            return true;
        }
        if (remainingDepth == 0) {
            return false;
        }
        int frameCount = driver.findElements(By.tagName("iframe")).size();
        for (int index = 0; index < frameCount; index++) {
            boolean entered = false;
            try {
                List<WebElement> frames = driver.findElements(By.tagName("iframe"));
                if (index >= frames.size()) {
                    continue;
                }
                driver.switchTo().frame(frames.get(index));
                entered = true;
                if (textVisibleInCurrentOrNestedFrames(text, remainingDepth - 1)) {
                    return true;
                }
            } catch (RuntimeException ignored) {
                // frame re-rendered; continue
            } finally {
                if (entered) {
                    try {
                        driver.switchTo().parentFrame();
                    } catch (RuntimeException e) {
                        driver.switchTo().defaultContent();
                    }
                }
            }
        }
        return false;
    }

    private boolean textVisibleInCurrentFrame(String text) {
        String lit = xpathLiteral(text);
        for (WebElement m : driver.findElements(By.xpath(
                "//*[self::button or self::a or @role='button' or self::span][contains(normalize-space(.)," + lit + ")]"))) {
            try {
                scrollIntoView(m);
                if (m.isDisplayed()) {
                    return true;
                }
            } catch (RuntimeException ignore) {
                // try next match
            }
        }
        return textPresent(text);
    }
}
