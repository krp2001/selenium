@echo off
REM ===================================================================
REM  run-all.bat  -  runs ALL 5 scenarios in sequence (the full suite).
REM  Just double-click. Chrome opens; approve Duo once when prompted.
REM  NOTE: Scenarios 2-5 need their locators filled in first, and
REM  Scenario 4 is expected to FAIL by design.
REM ===================================================================
cd /d "%~dp0"
set "MVN=%USERPROFILE%\apache-maven\apache-maven-3.9.9\bin\mvn.cmd"

echo Running all 5 scenarios (Chrome will open; approve Duo once)...
echo.
call "%MVN%" clean test

echo.
echo ============================================================
echo Done. Check these:
echo   Report      : reports\AutomationReport.html
echo   Screenshots : Screenshots\
echo   Saved PDF   : output-pdfs\
echo ============================================================
pause
