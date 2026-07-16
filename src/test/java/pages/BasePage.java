package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Shared base for all Page Objects, following the INFO6255 reference doc
 * (section 7.2). Holds the {@link WebDriver} + a {@link WebDriverWait} and
 * provides {@link #clickElement(WebElement)} / {@link #enterText(WebElement,
 * String)} helpers so pages avoid duplicating wait-then-act boilerplate.
 *
 * <p>Pages extend this class and call {@code PageFactory.initElements(driver,
 * this)} in their constructor to wire up their {@code @FindBy} fields.
 */
public class BasePage {

    /** Default explicit-wait window, in seconds (doc uses 10). */
    protected static final int DEFAULT_TIMEOUT_SECONDS = 10;

    protected WebDriver driver;
    protected WebDriverWait wait;

    public BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(DEFAULT_TIMEOUT_SECONDS));
    }

    /** Waits for the element to be clickable, then clicks it. */
    protected void clickElement(WebElement element) {
        wait.until(ExpectedConditions.elementToBeClickable(element));
        element.click();
    }

    /** Waits for the element to be visible, clears it, then types {@code text}. */
    protected void enterText(WebElement element, String text) {
        wait.until(ExpectedConditions.visibilityOf(element));
        element.clear();
        element.sendKeys(text);
    }

    /** Scrolls to the very bottom of the page (used by Scenarios 3 and 5). */
    protected void scrollToBottom() {
        ((JavascriptExecutor) driver).executeScript("window.scrollTo(0, document.body.scrollHeight);");
    }

    /** Scrolls the given element into view (centered). */
    protected void scrollIntoView(WebElement element) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block:'center'});", element);
    }

    // ---- shared locator/interaction helpers (used across scenarios) ----

    /** @return true if any element matches the locator (present in the DOM). */
    protected boolean isPresent(By locator) {
        return !driver.findElements(locator).isEmpty();
    }

    /** @return the first visible+enabled element among the locators, or null. */
    protected WebElement firstVisible(By... locators) {
        for (By by : locators) {
            for (WebElement e : driver.findElements(by)) {
                try {
                    if (e.isDisplayed() && e.isEnabled()) {
                        return e;
                    }
                } catch (RuntimeException ignore) {
                    // stale; try next
                }
            }
        }
        return null;
    }

    /** Clicks the first clickable element among the locators (waits up to the default wait); throws if none. */
    protected void clickFirst(By... locators) {
        clickWaiting(locators);
    }

    /**
     * Clicks the first present element among the locators; returns whether it clicked.
     * Only waits briefly (2s) when nothing is present, so optional clicks stay fast.
     */
    protected boolean clickFirstIfPresent(By... locators) {
        WebElement el = firstVisible(locators);
        if (el == null) {
            try {
                el = new WebDriverWait(driver, Duration.ofSeconds(2)).until(d -> firstVisible(locators));
            } catch (RuntimeException e) {
                return false;
            }
        }
        try {
            scrollIntoView(el);
            el.click();
        } catch (RuntimeException ex) {
            try {
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", el);
            } catch (RuntimeException ignore) {
                return false;
            }
        }
        return true;
    }

    /**
     * Clicks an element by its visible text - robustly. Waits for a visible match,
     * matches the text on a link/button/role=button, or the clickable <i>ancestor</i>
     * of a text node (for nested links), case-insensitively, and finally any element;
     * scrolls into view and falls back to a JavaScript click.
     */
    protected void clickText(String text) {
        String lit = xpathLiteral(text);
        String lowerLit = xpathLiteral(text.toLowerCase());
        String tr = "translate(normalize-space(.),'ABCDEFGHIJKLMNOPQRSTUVWXYZ','abcdefghijklmnopqrstuvwxyz')";
        clickWaiting(
                By.xpath("//*[self::a or self::button or @role='button'][normalize-space(.)=" + lit + "]"),
                By.xpath("//*[normalize-space(.)=" + lit + "]"
                        + "/ancestor-or-self::*[self::a or self::button or @role='button' or @tabindex][1]"),
                By.xpath("//*[self::a or self::button or @role='button'][" + tr + "=" + lowerLit + "]"),
                By.xpath("//a[contains(normalize-space(.)," + lit + ")] | //button[contains(normalize-space(.)," + lit + ")]"),
                By.xpath("//*[normalize-space(.)=" + lit + "]"),
                By.xpath("//*[" + tr + "=" + lowerLit + "]"));
    }

    /** Best-effort: clicks by text if present; returns whether it clicked. */
    protected boolean clickTextIfPresent(String text) {
        try {
            clickText(text);
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Waits for the first visible match among the locators, scrolls to it, and clicks (JS fallback). */
    protected void clickWaiting(By... locators) {
        WebElement el = wait.until(d -> {
            for (By by : locators) {
                for (WebElement e : d.findElements(by)) {
                    try {
                        if (e.isDisplayed()) {
                            return e;
                        }
                    } catch (RuntimeException ignore) {
                        // stale; try next
                    }
                }
            }
            return null;
        });
        scrollIntoView(el);
        try {
            el.click();
        } catch (RuntimeException ex) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", el);
        }
    }

    /** Scrolls to, focuses, clears and types into a field (best-effort click/clear). */
    protected void typeInto(WebElement field, String text) {
        scrollIntoView(field);
        try {
            field.click();
        } catch (RuntimeException ignore) {
            // not directly clickable; sendKeys may still work after scroll
        }
        try {
            field.clear();
        } catch (RuntimeException ignore) {
            // some inputs disallow clear(); ignore
        }
        field.sendKeys(text);
    }

    /** Waits for the first field among the locators, then types {@code text}. */
    protected void type(String text, By... locators) {
        WebElement field = firstVisible(locators);
        if (field == null) {
            field = wait.until(d -> firstVisible(locators));
        }
        typeInto(field, text);
    }

    /** Selects an option by visible text in the first present {@code <select>}. */
    protected void selectByText(String value, By... locators) {
        WebElement select = firstVisible(locators);
        if (select == null) {
            select = wait.until(d -> firstVisible(locators));
        }
        new Select(select).selectByVisibleText(value);
    }

    /** @return true if the page body text currently contains {@code text}. */
    protected boolean textPresent(String text) {
        try {
            return driver.findElement(By.tagName("body")).getText().contains(text);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Waits up to {@code seconds} for the page body to contain {@code text}. */
    protected boolean waitForText(String text, int seconds) {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(seconds)).until(d -> textPresent(text));
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Builds a safe XPath string literal (handles embedded quotes). */
    protected static String xpathLiteral(String value) {
        if (!value.contains("'")) {
            return "'" + value + "'";
        }
        if (!value.contains("\"")) {
            return "\"" + value + "\"";
        }
        return "concat('" + value.replace("'", "',\"'\",'") + "')";
    }

    /**
     * If a new browser window/tab opened relative to {@code before}, switch to it.
     * @return true if it switched to a new window
     */
    protected boolean switchToNewWindowIfOpened(java.util.Set<String> before) {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(6))
                    .until(d -> d.getWindowHandles().size() > before.size());
        } catch (RuntimeException ignore) {
            return false; // no new window opened; stay put
        }
        for (String handle : driver.getWindowHandles()) {
            if (!before.contains(handle)) {
                driver.switchTo().window(handle);
                return true;
            }
        }
        return false;
    }

    /** Sleeps quietly for {@code millis}, preserving the interrupt flag. */
    protected void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
