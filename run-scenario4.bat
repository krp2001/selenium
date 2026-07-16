@echo off
REM ===================================================================
REM  run-scenario4.bat  -  runs ONLY Scenario 4 (negative dataset test).
REM  This scenario is SUPPOSED to fail - that is the correct result.
REM  Just double-click. Chrome opens; approve Duo once when prompted.
REM ===================================================================
cd /d "%~dp0"
set "MVN=%USERPROFILE%\apache-maven\apache-maven-3.9.9\bin\mvn.cmd"

echo Running Scenario 4 only (this scenario is EXPECTED to fail)...
echo.
call "%MVN%" clean test "-DsuiteFile=src/test/resources/testng-scenario4.xml"

echo.
echo ============================================================
echo Done. A FAILED Scenario 4 is the CORRECT outcome here.
echo Check:  reports\AutomationReport.html  (should show Scenario 4 = Fail)
echo         Screenshots\Scenario4_DatasetDownload\
echo ============================================================
pause
