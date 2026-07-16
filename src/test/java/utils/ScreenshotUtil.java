package utils;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;


/**
 * Captures browser screenshots and writes them under the project's
 * {@code Screenshots/} directory.
 *
 * <p>Two capture styles:
 * <ul>
 *   <li>{@link #capture(WebDriver, String, String)} &mdash; scenario-scoped.
 *       Writes to {@code Screenshots/<scenarioName>/<stepLabel>_<timestamp>.png},
 *       so each scenario's step-by-step captures stay in their own folder. This
 *       is what the data-driven scenario tests use.</li>
 *   <li>{@link #capture(WebDriver, String)} &mdash; flat. Writes to
 *       {@code Screenshots/<name>_<timestamp>.png}. Kept for
 *       {@link ReportListener}'s on-failure capture, which has no scenario
 *       context.</li>
 * </ul>
 * File names are timestamped ({@code yyyyMMdd_HHmmss_SSS}) so captures never
 * overwrite one another. Both methods are best-effort and never throw, so they
 * are safe to call from a listener during teardown.
 */
public class ScreenshotUtil {

    private static final String SCREENSHOT_DIR = "Screenshots";
    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    private ScreenshotUtil() {
        // Static utility; not instantiable.
    }

    /**
     * Scenario-scoped capture. Saves to
     * {@code Screenshots/<scenarioName>/<stepLabel>_<timestamp>.png}.
     *
     * @param driver       the active WebDriver
     * @param scenarioName sub-folder name, e.g. {@code "Scenario1_Transcript"}
     * @param stepLabel    base file name, e.g. {@code "step-a-login-before"}
     * @return absolute path to the saved screenshot, or {@code null} on failure
     */
    public static String capture(WebDriver driver, String scenarioName, String stepLabel) {
        return write(driver, Paths.get(SCREENSHOT_DIR, sanitize(scenarioName)), stepLabel);
    }

    /**
     * Flat capture. Saves to {@code Screenshots/<name>_<timestamp>.png}.
     *
     * @param driver the active WebDriver
     * @param name   a base name for the file (typically the test method name)
     * @return absolute path to the saved screenshot, or {@code null} on failure
     */
    public static String capture(WebDriver driver, String name) {
        return write(driver, Paths.get(SCREENSHOT_DIR), name);
    }

    private static String write(WebDriver driver, Path dir, String label) {
        if (driver == null) {
            return null;
        }
        try {
            Files.createDirectories(dir);

            String fileName = sanitize(label) + "_" + LocalDateTime.now().format(TIMESTAMP) + ".png";
            Path target = dir.resolve(fileName);

            File source = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
            Files.copy(source.toPath(), target);

            return target.toAbsolutePath().toString();
        } catch (IOException | RuntimeException e) {
            System.out.println("[ScreenshotUtil] Failed to capture screenshot: " + e.getMessage());
            return null;
        }
    }

    private static String sanitize(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "screenshot";
        }
        return name.replaceAll("[^a-zA-Z0-9-_]", "_");
    }
}
