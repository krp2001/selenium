package dev;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.io.BufferedReader;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/**
 * DEV TOOL - not part of the test suite (no {@code @Test}, so TestNG never runs it).
 *
 * <p>Helps find real locators for the NEU pages. It opens a Chrome window; you log
 * in (approve Duo once) and navigate wherever you like. Each time you press ENTER
 * in the console, it lists every visible clickable element on the current page -
 * along with a suggested Selenium locator - and <b>saves it to
 * {@code locator-output.txt}</b> in the project folder so nothing is lost when the
 * window scrolls or closes.
 *
 * <p>Run it with the {@code find-locators.bat} launcher in the project root.
 * Optionally pass a starting URL as the first argument; defaults to My NEU.
 *
 * <p>Safe to delete before submitting the assignment - nothing else depends on it.
 */
public class LocatorDumper {

    private static final String DEFAULT_URL = "https://me.northeastern.edu";
    private static final String OUTPUT_FILE = "locator-output.txt";

    /** Counts saved pages so each page's full HTML gets its own file. */
    private static int pageCounter = 0;

    public static void main(String[] args) throws Exception {
        String outPath = Paths.get(OUTPUT_FILE).toAbsolutePath().toString();

        System.out.println("==================== NEU Locator Dumper ====================");
        System.out.println("1. A Chrome window will open at the My NEU login page.");
        System.out.println("2. Log in and approve Duo (press Enter once on your prompt).");
        System.out.println("3. Navigate to a page you want locators for.");
        System.out.println("4. Come back to THIS window and press ENTER. The page's elements");
        System.out.println("   are SAVED to a file (not just shown here). Repeat per page.");
        System.out.println("5. Type  q  then ENTER to finish.");
        System.out.println();
        System.out.println("   Everything is saved to:");
        System.out.println("   " + outPath);
        System.out.println("============================================================\n");

        WebDriverManager.chromedriver().setup();
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--start-maximized");
        options.addArguments("--remote-allow-origins=*");
        WebDriver driver = new ChromeDriver(options);

        // Truncate + open the output file once, auto-flushing after each write.
        try (PrintStream fileOut =
                     new PrintStream(new FileOutputStream(OUTPUT_FILE, false), true, StandardCharsets.UTF_8.name())) {

            fileOut.println("NEU Locator Dumper output");
            fileOut.println("=========================");

            String start = (args.length > 0) ? args[0] : DEFAULT_URL;
            driver.get(start);

            BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
            int pageCount = 0;
            while (true) {
                System.out.println("\n>>> Navigate to the page you want, then press ENTER to SAVE it (or type q to quit)...");
                String line = in.readLine();
                if (line != null && line.trim().equalsIgnoreCase("q")) {
                    break;
                }
                pageCount++;
                int found = dumpElements(driver, fileOut);
                // Short summary on screen; full detail goes to the file.
                System.out.println("    Saved page #" + pageCount + " (" + found
                        + " elements) to " + OUTPUT_FILE);
            }
        } finally {
            driver.quit();
        }

        System.out.println("\nDone. Browser closed.");
        System.out.println("Open this file and copy its contents back to Claude:");
        System.out.println("   " + outPath);
    }

    /** Convenience overload that writes to the console. */
    public static int dumpElements(WebDriver driver) {
        return dumpElements(driver, System.out);
    }

    /**
     * Lists every visible clickable element on the current page (and one level of
     * iframes) to {@code out}, with a suggested {@link By} locator for each.
     *
     * @return the number of elements listed
     */
    public static int dumpElements(WebDriver driver, PrintStream out) {
        // If a new tab/window opened (e.g. "Unofficial Transcript" opens the Banner
        // form in a new tab), switch to the most recently opened one so we dump the
        // page the user is actually looking at - not the original tab.
        try {
            java.util.List<String> handles = new java.util.ArrayList<>(driver.getWindowHandles());
            if (!handles.isEmpty()) {
                driver.switchTo().window(handles.get(handles.size() - 1));
                if (handles.size() > 1) {
                    out.println("   (" + handles.size() + " tabs open - dumping the newest one)");
                }
            }
        } catch (Exception ignore) {
            // Could not enumerate/switch windows; dump whatever is current.
        }

        out.println();
        out.println("========================================================");
        out.println(" PAGE");
        out.println("   Title: " + driver.getTitle());
        out.println("   URL  : " + driver.getCurrentUrl());
        out.println("========================================================");

        int count = dumpContext(driver, out, "");

        // NEU/Banner pages often embed content in iframes. Peek one level in.
        List<WebElement> frames = driver.findElements(By.tagName("iframe"));
        if (!frames.isEmpty()) {
            out.println("\n   This page has " + frames.size()
                    + " iframe(s). Elements inside each are listed below.");
            out.println("   (If the element you want is in an iframe, tell Claude the iframe number.)");
            for (int i = 0; i < frames.size(); i++) {
                try {
                    driver.switchTo().frame(i);
                    out.println("\n   ---- inside iframe [" + i + "] ----");
                    count += dumpContext(driver, out, "   ");
                } catch (Exception e) {
                    out.println("   (could not read iframe " + i + ": " + e.getMessage() + ")");
                } finally {
                    driver.switchTo().defaultContent();
                }
            }
        }
        // Also save the full HTML of this page so exact structures (e.g. the
        // Angular ui-select dropdowns) can be read precisely, not just guessed.
        savePageSource(driver, out);

        out.println();
        return count;
    }

    /** Writes the current page's full HTML to page-source-N.html in the project. */
    private static void savePageSource(WebDriver driver, PrintStream out) {
        pageCounter++;
        String fileName = "page-source-" + pageCounter + ".html";
        try {
            Files.write(Paths.get(fileName),
                    driver.getPageSource().getBytes(StandardCharsets.UTF_8));
            out.println("   [full HTML saved to " + fileName + "]");
        } catch (Exception e) {
            out.println("   [could not save page HTML: " + e.getMessage() + "]");
        }
    }

    private static int dumpContext(WebDriver driver, PrintStream out, String indent) {
        List<WebElement> elements = driver.findElements(By.cssSelector(
                "a, button, input:not([type='hidden']), select, textarea, [role='button'], [onclick]"));
        int shown = 0;
        for (WebElement el : elements) {
            try {
                if (!el.isDisplayed()) {
                    continue;
                }
                String tag = el.getTagName();
                String id = safe(el.getAttribute("id"));
                String name = safe(el.getAttribute("name"));
                String type = safe(el.getAttribute("type"));
                String aria = safe(el.getAttribute("aria-label"));
                String text = shorten(el.getText());

                StringBuilder line = new StringBuilder();
                line.append(indent).append("  [").append(shown).append("] <").append(tag).append(">");
                if (!id.isEmpty()) line.append(" id='").append(id).append("'");
                if (!name.isEmpty()) line.append(" name='").append(name).append("'");
                if (!type.isEmpty()) line.append(" type='").append(type).append("'");
                if (!aria.isEmpty()) line.append(" aria-label='").append(aria).append("'");
                if (!text.isEmpty()) line.append(" text='").append(text).append("'");

                out.println(line);
                out.println(indent + "        SUGGESTED: " + suggest(tag, id, name, text));
                shown++;
            } catch (Exception ignore) {
                // Element went stale or is unreadable; skip it.
            }
        }
        if (shown == 0) {
            out.println(indent + "  (no visible clickable elements found in this context)");
        }
        return shown;
    }

    /** Picks the most stable locator available for an element. */
    private static String suggest(String tag, String id, String name, String text) {
        if (!id.isEmpty()) {
            return "By.id(\"" + id + "\")";
        }
        if (!name.isEmpty()) {
            return "By.name(\"" + name + "\")";
        }
        if ("a".equals(tag) && !text.isEmpty()) {
            return "By.linkText(\"" + text + "\")";
        }
        if (!text.isEmpty()) {
            return "By.xpath(\"//" + tag + "[normalize-space()='" + text + "']\")";
        }
        return "(no stable attribute - inspect this one manually)";
    }

    private static String safe(String value) {
        return (value == null) ? "" : value.trim();
    }

    private static String shorten(String text) {
        if (text == null) {
            return "";
        }
        String oneLine = text.replaceAll("\\s+", " ").trim();
        return (oneLine.length() > 50) ? oneLine.substring(0, 50) + "..." : oneLine;
    }
}
