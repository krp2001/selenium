package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Page Object for Scenario 2 - creating Canvas calendar events.
 *
 * <p>Logic ported from the team's verified working solution. Canvas signs in via
 * the Microsoft session already established, so this just opens the calendar and
 * drives the full event editor: it clicks "+", opens "More Options" for the full
 * form (which has the Details field and stable ids), fills every field from the
 * Excel row, and submits. Verified field ids: {@code calendar_event_title},
 * {@code calendar_event_date}, {@code calendar_event_start_time/end_time},
 * {@code calendar_event_location_name}, {@code calendar_event_context_id}.
 */
public class CanvasCalendarPage extends BasePage {

    public static final String CALENDAR_URL = "https://northeastern.instructure.com/calendar";
    private static final String MORE_OPTIONS = "More Options";
    private static final String CREATE_EVENT = "Create Event";

    public CanvasCalendarPage(WebDriver driver) {
        super(driver);
    }

    /** (a) Opens the Canvas Calendar and waits until the create-event control is present. */
    public void openCalendar() {
        driver.get(CALENDAR_URL);
        wait.until(d -> firstVisible(
                By.id("create_new_event_link"),
                By.cssSelector("button[data-testid='calendar-create-event-button']"),
                By.cssSelector(".fc-view-container, .calendar-content"),
                By.xpath("//button[@aria-label='Create New Event' or @title='Create New Event']")) != null);
    }

    /** (b) Opens the full event editor via "+" then "More Options"; waits for the Title field. */
    public void openEventEditor() {
        clickFirst(
                By.id("create_new_event_link"),
                By.cssSelector("button[data-testid='calendar-create-event-button']"),
                By.xpath("//button[@aria-label='Create New Event' or @title='Create New Event']"),
                By.xpath("//*[self::button or self::a][normalize-space(.)='+']"));
        // The quick dialog lacks a Details field; "More Options" opens the full editor.
        if (waitForText(MORE_OPTIONS, 8)) {
            clickText(MORE_OPTIONS);
        }
        wait.until(d -> firstVisible(
                By.id("calendar_event_title"),
                By.name("calendar_event[title]"),
                By.cssSelector("input[placeholder*='Title' i]")) != null);
    }

    /** (b) Fills every field of the full editor from one Excel row. */
    public void populateEvent(Map<String, String> event) {
        type(event.get("Title"),
                By.id("calendar_event_title"), By.name("calendar_event[title]"),
                By.cssSelector("input[placeholder*='Title' i]"));

        // Requirement: use the date selector and pick a non-default date.
        pickDate(parseFlexibleDate(event.get("Date")));

        typeTime(event.get("Start Time"),
                By.id("calendar_event_start_time"), By.name("calendar_event[start_time]"),
                By.cssSelector("input[placeholder*='Start' i]"));
        typeTime(event.get("End Time"),
                By.id("calendar_event_end_time"), By.name("calendar_event[end_time]"),
                By.cssSelector("input[placeholder*='End' i]"));

        type(event.get("Location"),
                By.id("calendar_event_location_name"), By.name("calendar_event[location_name]"),
                By.cssSelector("input[placeholder*='Location' i]"));

        setCalendar(event.get("Calendar"));
        setDescription(event.get("Details"));
    }

    /** (b) Submits the event editor. */
    public void submitEvent() {
        clickFirst(
                By.xpath("//button[contains(normalize-space(.)," + xpathLiteral(CREATE_EVENT) + ")]"),
                By.cssSelector("button.event-details-footer.btn-primary"),
                By.cssSelector("#editCalendarEventFull button[type='submit']"),
                By.cssSelector("button[type='submit']"));
    }

    /** @return true if an event with {@code title} becomes visible within {@code seconds}. */
    public boolean isEventVisible(String title, int seconds) {
        return waitForText(title, seconds);
    }

    // ---- date picker ----

    private void pickDate(LocalDate date) {
        WebElement dateField = firstVisible(
                By.id("calendar_event_date"), By.name("calendar_event[date]"),
                By.cssSelector("input.date_field"),
                By.xpath("//label[contains(normalize-space(.),'Date')]/following::input[1]"));
        if (dateField == null) {
            dateField = wait.until(d -> firstVisible(By.id("calendar_event_date"), By.name("calendar_event[date]")));
        }
        dateField.click();
        if (!navigateJQueryDatePicker(date) && !navigateReactDatePicker(date)) {
            // Last resort: clear (Ctrl+A then Delete - no Cmd+A, which leaks an 'a' on Windows)
            // and type the ISO date.
            dateField.sendKeys(Keys.chord(Keys.CONTROL, "a"));
            dateField.sendKeys(Keys.DELETE);
            dateField.sendKeys(date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
            dateField.sendKeys(Keys.ESCAPE);
        }
        System.out.println("Canvas date field set to: " + dateField.getAttribute("value"));
    }

    /** Classic Canvas jQuery UI datepicker ({@code #ui-datepicker-div}). */
    private boolean navigateJQueryDatePicker(LocalDate date) {
        By popup = By.id("ui-datepicker-div");
        boolean visible = false;
        for (int poll = 0; poll < 6 && !visible; poll++) {
            visible = isPresent(popup);
            if (!visible) {
                sleepQuietly(500);
            }
        }
        if (!visible) {
            return false;
        }
        String target = date.format(DateTimeFormatter.ofPattern("MMMM yyyy"));
        for (int guard = 0; guard < 24; guard++) {
            List<WebElement> title = driver.findElements(By.cssSelector("#ui-datepicker-div .ui-datepicker-title"));
            if (title.isEmpty()) {
                return false;
            }
            if (title.get(0).getText().trim().equalsIgnoreCase(target)) {
                break;
            }
            boolean goForward = shownIsBefore(title.get(0).getText().trim(), target);
            clickFirst(By.cssSelector("#ui-datepicker-div .ui-datepicker-" + (goForward ? "next" : "prev")));
        }
        clickFirst(By.xpath("//div[@id='ui-datepicker-div']//a[normalize-space(.)='" + date.getDayOfMonth() + "']"));
        return true;
    }

    /** React (InstUI) date input: a "Choose date" button opens a calendar dialog. */
    private boolean navigateReactDatePicker(LocalDate date) {
        boolean opened = clickFirstIfPresent(
                By.cssSelector("button[title*='date' i]"),
                By.cssSelector("button[aria-label*='calendar' i]"),
                By.xpath("//label[contains(normalize-space(.),'Date')]/following::button[1]"));
        if (!opened) {
            return false;
        }
        String targetMonth = date.format(DateTimeFormatter.ofPattern("MMMM yyyy"));
        for (int guard = 0; guard < 24; guard++) {
            if (isPresent(By.xpath("//*[@role='dialog']//*[normalize-space(.)=" + xpathLiteral(targetMonth) + "]"))) {
                break;
            }
            if (!clickFirstIfPresent(By.cssSelector("button[aria-label*='Next month' i], svg[name='IconArrowOpenEnd']"))) {
                break;
            }
        }
        String longDate = date.format(DateTimeFormatter.ofPattern("d MMMM yyyy"));
        return clickFirstIfPresent(
                By.xpath("//button[contains(@aria-label," + xpathLiteral(longDate) + ")]"),
                By.xpath("//*[@role='gridcell']//*[self::button or self::span][normalize-space(.)='"
                        + date.getDayOfMonth() + "']"));
    }

    private static boolean shownIsBefore(String shown, String target) {
        try {
            return LocalDate.parse("1 " + shown, DateTimeFormatter.ofPattern("d MMMM yyyy"))
                    .isBefore(LocalDate.parse("1 " + target, DateTimeFormatter.ofPattern("d MMMM yyyy")));
        } catch (RuntimeException e) {
            return true;
        }
    }

    // ---- time (React-controlled inputs) ----

    private void typeTime(String value, By... locators) {
        String expected = normalizeCanvasTime(value);
        WebElement field = firstVisible(locators);
        if (field == null) {
            field = wait.until(d -> firstVisible(locators));
        }
        replaceInputValue(field, expected);
    }

    private void replaceInputValue(WebElement field, String value) {
        ((JavascriptExecutor) driver).executeScript(
                "var el=arguments[0], value=arguments[1];"
                        + "el.scrollIntoView({block:'center'});"
                        + "document.querySelectorAll('.ui-tooltip').forEach(function(t){t.style.display='none';});"
                        + "var setter=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set;"
                        + "el.focus();"
                        + "setter.call(el,'');"
                        + "el.dispatchEvent(new Event('input',{bubbles:true}));"
                        + "setter.call(el,value);"
                        + "el.dispatchEvent(new Event('input',{bubbles:true}));"
                        + "el.dispatchEvent(new Event('change',{bubbles:true}));"
                        + "el.blur();",
                field, value);
        sleepQuietly(300);
    }

    private static String normalizeCanvasTime(String value) {
        String text = value == null ? "" : value.trim().replaceAll("\\s+", " ").toUpperCase(Locale.US);
        if (text.isEmpty()) {
            return text;
        }
        if (text.matches("\\d{1,2}\\s*(AM|PM)")) {
            text = text.replaceAll("\\s*(AM|PM)$", ":00 $1");
        }
        if (text.matches("\\d{1,2}:\\d{2}\\s*(AM|PM)")) {
            String[] pieces = text.replaceAll("\\s+", " ").split("[: ]");
            return String.format(Locale.US, "%d:%02d %s",
                    Integer.parseInt(pieces[0]), Integer.parseInt(pieces[1]), pieces[2]);
        }
        if (text.matches("\\d{1,2}:\\d{2}")) {
            String[] pieces = text.split(":");
            int hour = Integer.parseInt(pieces[0]);
            int minute = Integer.parseInt(pieces[1]);
            if (hour == 0) {
                return String.format(Locale.US, "12:%02d AM", minute);
            }
            if (hour < 12) {
                return String.format(Locale.US, "%d:%02d AM", hour, minute);
            }
            if (hour == 12) {
                return String.format(Locale.US, "12:%02d PM", minute);
            }
            return String.format(Locale.US, "%d:%02d PM", hour - 12, minute);
        }
        return text;
    }

    // ---- calendar + details ----

    private void setCalendar(String calendarName) {
        if (calendarName == null || calendarName.isEmpty()) {
            return;
        }
        if (isPresent(By.id("calendar_event_context_id")) || isPresent(By.name("calendar_event[context_code]"))) {
            try {
                selectByText(calendarName,
                        By.id("calendar_event_context_id"), By.name("calendar_event[context_code]"));
            } catch (RuntimeException e) {
                System.out.println("Calendar context left at default (" + e.getMessage() + ")");
            }
        }
    }

    private void setDescription(String details) {
        if (details == null) {
            return;
        }
        Object done = ((JavascriptExecutor) driver).executeScript(
                "try{if(window.tinymce&&tinymce.editors&&tinymce.editors.length){"
                        + "var eds=tinymce.editors;for(var i=0;i<eds.length;i++){var e=eds[i];"
                        + "if(eds.length===1||/desc|calendar_event/i.test(e.id||'')){"
                        + "e.setContent(arguments[0]);e.save();return true;}}}}catch(err){}return false;",
                details);
        if (Boolean.TRUE.equals(done)) {
            return;
        }
        List<WebElement> iframes = driver.findElements(By.cssSelector(
                "iframe[title*='Rich Content' i], iframe[id*='description' i], iframe.tox-edit-area__iframe"));
        if (!iframes.isEmpty()) {
            driver.switchTo().frame(iframes.get(0));
            WebElement body = driver.findElement(By.cssSelector("body"));
            try {
                body.clear();
            } catch (RuntimeException ignore) {
                // contenteditable body may not support clear()
            }
            body.sendKeys(details);
            driver.switchTo().defaultContent();
            return;
        }
        WebElement textarea = firstVisible(
                By.id("calendar_event_description"), By.name("calendar_event[description]"),
                By.cssSelector("textarea"), By.cssSelector("[contenteditable='true']"));
        if (textarea != null) {
            typeInto(textarea, details);
        }
    }

    // ---- date parsing (shared shape with the workbook) ----

    static LocalDate parseFlexibleDate(String value) {
        String text = value.trim();
        if (text.matches("\\d{1,2}[/-]\\d{1,2}[/-]\\d{2}")) {
            String[] parts = text.split("[/-]");
            return LocalDate.of(2000 + Integer.parseInt(parts[2]),
                    Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
        }
        List<DateTimeFormatter> formats = new ArrayList<>();
        formats.add(DateTimeFormatter.ISO_LOCAL_DATE);
        formats.add(DateTimeFormatter.ofPattern("M/d/uuuu"));
        formats.add(DateTimeFormatter.ofPattern("MM/dd/uuuu"));
        formats.add(DateTimeFormatter.ofPattern("M-d-uuuu"));
        formats.add(DateTimeFormatter.ofPattern("MMM d, uuuu"));
        formats.add(DateTimeFormatter.ofPattern("MMMM d, uuuu"));
        for (DateTimeFormatter formatter : formats) {
            try {
                return LocalDate.parse(text, formatter);
            } catch (DateTimeParseException ignored) {
                // try next
            }
        }
        throw new IllegalArgumentException("Unsupported date format in testdata.xlsx: " + value
                + " (accepted: 2026-07-20, 7/20/26, 07/20/2026, July 20, 2026)");
    }
}
