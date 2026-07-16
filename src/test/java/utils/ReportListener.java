package utils;

import base.BaseTest;
import org.openqa.selenium.WebDriver;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * TestNG listener that (1) logs each scenario's lifecycle, (2) captures a
 * screenshot on failure, and (3) writes the assignment's HTML report at the end
 * of the run (requirement 8) with exactly these columns:
 * <b>Test Scenario Name</b>, <b>Actual</b>, <b>Expected</b>, <b>Pass/Fail</b>.
 *
 * <p>Register once for the whole suite in {@code testng.xml}:
 * <pre>{@code <listeners><listener class-name="utils.ReportListener"/></listeners>}</pre>
 * so every scenario feeds the report automatically with no per-class wiring.
 *
 * <p>Expected/Actual come from {@link TestReporter} calls inside each scenario.
 * When a scenario doesn't set them, sensible defaults are used (the failure
 * message becomes "Actual" on a failed test), so the report is always complete.
 */
public class ReportListener implements ITestListener {

    /** Where the HTML report is written. */
    private static final String REPORT_DIR = "reports";
    private static final String REPORT_FILE = "AutomationReport.html";

    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** Collected rows, one per scenario, in execution order. */
    private final List<Row> rows = new ArrayList<>();

    // ---- lifecycle logging + row collection ----

    @Override
    public void onStart(ITestContext context) {
        System.out.println("==== Suite started: " + context.getName() + " ====");
    }

    @Override
    public void onTestStart(ITestResult result) {
        System.out.println("[START]  " + scenarioName(result));
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        System.out.println("[PASS]   " + scenarioName(result));
        rows.add(buildRow(result, "PASS"));
    }

    @Override
    public void onTestFailure(ITestResult result) {
        System.out.println("[FAIL]   " + scenarioName(result) + " -> " + throwableMessage(result));
        rows.add(buildRow(result, "FAIL"));

        WebDriver driver = driverFrom(result);
        if (driver != null) {
            String path = ScreenshotUtil.capture(driver, result.getName());
            if (path != null) {
                System.out.println("[FAIL]   screenshot saved: " + path);
            }
        }
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        System.out.println("[SKIP]   " + scenarioName(result));
        rows.add(buildRow(result, "SKIP"));
    }

    @Override
    public void onFinish(ITestContext context) {
        System.out.println("==== Suite finished: " + context.getName()
                + " | passed=" + context.getPassedTests().size()
                + " failed=" + context.getFailedTests().size()
                + " skipped=" + context.getSkippedTests().size() + " ====");
        System.out.println("---- Scenario timings ----");
        long total = 0;
        for (Row r : rows) {
            total += r.seconds;
            System.out.println(String.format("  %-6s %4ds  %s", r.status, r.seconds, r.scenario));
        }
        System.out.println("  TOTAL " + total + "s across " + rows.size() + " scenario(s)");
        writeHtmlReport();
    }

    // ---- row construction ----

    private Row buildRow(ITestResult result, String status) {
        String scenario = scenarioName(result);

        Object expectedAttr = result.getAttribute(TestReporter.ATTR_EXPECTED);
        Object actualAttr = result.getAttribute(TestReporter.ATTR_ACTUAL);

        String expected = (expectedAttr != null) ? expectedAttr.toString() : "Scenario completes successfully";

        String actual;
        if (actualAttr != null) {
            actual = actualAttr.toString();
        } else if ("FAIL".equals(status)) {
            actual = throwableMessage(result);
        } else {
            actual = "-";
        }

        // Scenario duration in seconds (end may not be set yet in the listener, so
        // measure from start to now).
        long seconds = Math.max(0, (System.currentTimeMillis() - result.getStartMillis()) / 1000);

        return new Row(scenario, actual, expected, status, seconds);
    }

    /** Uses the @Test description if provided, otherwise Class#method. */
    private static String scenarioName(ITestResult result) {
        String description = result.getMethod().getDescription();
        if (description != null && !description.trim().isEmpty()) {
            return description.trim();
        }
        return result.getTestClass().getRealClass().getSimpleName() + "#" + result.getName();
    }

    private static String throwableMessage(ITestResult result) {
        Throwable t = result.getThrowable();
        if (t == null) {
            return "no message";
        }
        return (t.getMessage() != null) ? t.getMessage() : t.getClass().getSimpleName();
    }

    private static WebDriver driverFrom(ITestResult result) {
        Object instance = result.getInstance();
        if (instance instanceof BaseTest) {
            return ((BaseTest) instance).getDriver();
        }
        return null;
    }

    // ---- HTML generation ----

    private void writeHtmlReport() {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n<meta charset=\"UTF-8\"/>\n")
                .append("<title>INFO6255 Selenium Automation Report</title>\n")
                .append("<style>\n")
                .append("body{font-family:Segoe UI,Arial,sans-serif;margin:24px;color:#222;}\n")
                .append("h1{font-size:20px;margin-bottom:4px;}\n")
                .append(".meta{color:#666;font-size:13px;margin-bottom:16px;}\n")
                .append("table{border-collapse:collapse;width:100%;font-size:14px;}\n")
                .append("th,td{border:1px solid #ccc;padding:8px 10px;text-align:left;vertical-align:top;}\n")
                .append("th{background:#c8102e;color:#fff;}\n") // Northeastern red
                .append("tr:nth-child(even){background:#f7f7f7;}\n")
                .append(".pass{color:#137333;font-weight:bold;}\n")
                .append(".fail{color:#c5221f;font-weight:bold;}\n")
                .append(".skip{color:#a06a00;font-weight:bold;}\n")
                .append("</style>\n</head>\n<body>\n");

        int passed = 0, failed = 0, skipped = 0;
        for (Row r : rows) {
            if ("PASS".equals(r.status)) passed++;
            else if ("FAIL".equals(r.status)) failed++;
            else skipped++;
        }

        html.append("<h1>INFO6255 &ndash; Selenium Test Automation Report</h1>\n")
                .append("<div class=\"meta\">Generated: ").append(LocalDateTime.now().format(STAMP))
                .append(" &nbsp;|&nbsp; Total: ").append(rows.size())
                .append(" &nbsp;|&nbsp; Passed: ").append(passed)
                .append(" &nbsp;|&nbsp; Failed: ").append(failed)
                .append(" &nbsp;|&nbsp; Skipped: ").append(skipped)
                .append("</div>\n");

        html.append("<table>\n<thead>\n<tr>")
                .append("<th>Test Scenario Name</th>")
                .append("<th>Actual</th>")
                .append("<th>Expected</th>")
                .append("<th>Pass/Fail</th>")
                .append("<th>Time (s)</th>")
                .append("</tr>\n</thead>\n<tbody>\n");

        if (rows.isEmpty()) {
            html.append("<tr><td colspan=\"5\" style=\"text-align:center;color:#666;\">")
                    .append("No scenarios were executed.</td></tr>\n");
        } else {
            for (Row r : rows) {
                String cssClass = "PASS".equals(r.status) ? "pass"
                        : "FAIL".equals(r.status) ? "fail" : "skip";
                String verdict = "PASS".equals(r.status) ? "Pass"
                        : "FAIL".equals(r.status) ? "Fail" : "Skipped";
                html.append("<tr>")
                        .append("<td>").append(escape(r.scenario)).append("</td>")
                        .append("<td>").append(escape(r.actual)).append("</td>")
                        .append("<td>").append(escape(r.expected)).append("</td>")
                        .append("<td class=\"").append(cssClass).append("\">").append(verdict).append("</td>")
                        .append("<td>").append(r.seconds).append("</td>")
                        .append("</tr>\n");
            }
        }

        html.append("</tbody>\n</table>\n</body>\n</html>\n");

        try {
            Path dir = Paths.get(REPORT_DIR);
            Files.createDirectories(dir);
            Path target = dir.resolve(REPORT_FILE);
            Files.write(target, html.toString().getBytes(StandardCharsets.UTF_8));
            System.out.println("==== HTML report written: " + target.toAbsolutePath() + " ====");
        } catch (IOException e) {
            System.out.println("[ReportListener] Failed to write HTML report: " + e.getMessage());
        }
    }

    private static String escape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    /** One report row = one scenario result. */
    private static final class Row {
        final String scenario;
        final String actual;
        final String expected;
        final String status; // PASS | FAIL | SKIP
        final long seconds;

        Row(String scenario, String actual, String expected, String status, long seconds) {
            this.scenario = scenario;
            this.actual = actual;
            this.expected = expected;
            this.status = status;
            this.seconds = seconds;
        }
    }
}
