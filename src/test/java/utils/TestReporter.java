package utils;

import org.testng.ITestResult;
import org.testng.Reporter;

/**
 * Tiny helper that lets each scenario record its <b>Expected</b> and
 * <b>Actual</b> values for the HTML report (assignment requirement 8).
 *
 * <p>Values are stashed as attributes on the currently-running TestNG result;
 * {@link ReportListener} reads them back when a test finishes and writes them
 * into the report's Expected / Actual columns. Usage inside a scenario:
 * <pre>{@code
 *   TestReporter.record("Transcript displayed, no error banner",
 *                       "Transcript displayed, no error banner");
 * }</pre>
 *
 * <p>Safe to call anywhere inside a {@code @Test} (or its config methods). If no
 * test is currently running the calls are simply ignored.
 */
public final class TestReporter {

    static final String ATTR_EXPECTED = "report.expected";
    static final String ATTR_ACTUAL = "report.actual";

    private TestReporter() {
        // Static helper; not instantiable.
    }

    /** Records the expected outcome for the current scenario. */
    public static void setExpected(String expected) {
        ITestResult result = Reporter.getCurrentTestResult();
        if (result != null) {
            result.setAttribute(ATTR_EXPECTED, expected);
        }
    }

    /** Records the actual outcome for the current scenario. */
    public static void setActual(String actual) {
        ITestResult result = Reporter.getCurrentTestResult();
        if (result != null) {
            result.setAttribute(ATTR_ACTUAL, actual);
        }
    }

    /** Convenience: records both expected and actual in one call. */
    public static void record(String expected, String actual) {
        setExpected(expected);
        setActual(actual);
    }
}
