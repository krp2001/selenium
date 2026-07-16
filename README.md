# INFO6255 – Selenium Test Automation

A data-driven UI test automation framework I built for INFO6255 (Software Quality
and Testing) at Northeastern University. It uses **Java + Maven + TestNG +
Selenium 4** to automate five real Northeastern web workflows end-to-end, taking
screenshots at every step and producing an HTML report.

## What it automates

| # | Scenario | Outcome |
|---|----------|---------|
| 1 | Download the latest unofficial transcript (My NEU → Student Hub → Banner) and save it as a PDF | Pass |
| 2 | Add two calendar events in Canvas (data-driven) | Pass |
| 3 | Reserve a study room at Snell Library | Pass |
| 4 | Download a dataset from the Digital Repository Service | **Fails on purpose** (required negative test) |
| 5 | Update the Academic Calendar (uncheck a calendar, verify "Add to My Calendar") | Pass |

All five run back-to-back in a single browser session. Scenario 4 is designed to
fail, and the run continues to Scenario 5 automatically.

## Tech stack

- Java 11, Maven
- Selenium WebDriver 4.15
- TestNG 7.8 (suites in `src/test/resources`)
- Apache POI (reads test data from Excel)
- WebDriverManager (auto-manages the Chrome driver)
- Page Object Model

## Prerequisites

- **JDK 11+**
- **Google Chrome** (the tests drive Chrome)
- **Maven** (on your PATH, or use the `run-*.bat` launchers)

## Setup

1. **Create your data file** from the template:
   ```
   copy src\test\resources\testdata\testdata.template.xlsx src\test\resources\testdata\testdata.xlsx
   ```
2. Open `testdata.xlsx` and fill the **`Login`** sheet:
   - `Username` = your NEU email (e.g. `name@northeastern.edu`)
   - `Password` = your NEU password
   - The `Login` sheet is the **only** place credentials live. The real
     `testdata.xlsx` is git-ignored, so it never gets pushed to GitHub.
3. *(Optional)* Adjust the per-scenario sheets (event titles/dates, etc.).

### Optional: encrypt your password

Instead of a plain-text password you can store an encrypted one:

1. Pick a secret passphrase and set it once (then open a new terminal):
   ```
   setx NEU_CIPHER_KEY "your-secret-passphrase"
   ```
2. Encrypt your password:
   ```
   encrypt-password.bat "your-NEU-password"
   ```
3. Paste the printed `enc:...` value into the Login sheet's `Password` cell.

At run time the framework decrypts it using `NEU_CIPHER_KEY` (which is never
stored in the project). Plain-text passwords still work if you skip this.

## Running

**All five scenarios** (produces the full report):
```
mvn clean test
```
or double-click **`run-all.bat`**.

**A single scenario:**
```
mvn clean test "-DsuiteFile=src/test/resources/testng-scenario1.xml"
```
or double-click **`run-scenario1.bat`** … **`run-scenario5.bat`**.

### Two-factor authentication

A Chrome window opens and logs in automatically. **Approve the Duo push on your
phone** when prompted — this is the only manual step. Scenario 1 needs Duo twice
(the My NEU login, then the Banner transcript login); the rest reuse the session.

## Outputs

- **HTML report:** `reports/AutomationReport.html` — columns: Scenario, Actual,
  Expected, Pass/Fail, Time (s)
- **Screenshots:** `Screenshots/<ScenarioName>/` — before/after every step
- **Transcript PDF:** `output-pdfs/Scenario1_Transcript.pdf`

## Project structure

```
src/test/java/
  base/     BaseTest         - browser lifecycle, shared login + Duo
  pages/    *Page            - Page Objects (one per scenario area)
  tests/    Scenario1..5Test - the five scenarios
  utils/    ExcelReader, ScreenshotUtil, ReportListener, TestReporter, CredentialCipher
  dev/      LocatorDumper    - helper for finding element locators (not a test)
src/test/resources/
  testng.xml                 - full 5-scenario suite
  testng-scenarioN.xml       - single-scenario suites
  testdata/testdata.template.xlsx - fill this in as testdata.xlsx
```

## Notes

- The dropdown/date-picker/iframe handling targets the live Northeastern portals,
  which can change; locators may need occasional updates.
- `dev/LocatorDumper` and the `page-source-*.html` / `locator-output.txt` files
  are development aids and are git-ignored.
