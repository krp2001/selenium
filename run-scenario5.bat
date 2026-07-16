@echo off
REM ===================================================================
REM  run-scenario5.bat  -  runs ONLY Scenario 5 (Academic Calendar).
REM  Just double-click. Chrome opens; approve Duo once when prompted.
REM ===================================================================
cd /d "%~dp0"
set "MVN=%USERPROFILE%\apache-maven\apache-maven-3.9.9\bin\mvn.cmd"

echo Running Scenario 5 only (Chrome will open; approve Duo once)...
echo.
call "%MVN%" clean test "-DsuiteFile=src/test/resources/testng-scenario5.xml"

echo.
echo ============================================================
echo Done. Check:  reports\AutomationReport.html
echo               Screenshots\Scenario5_AcademicCalendar\
echo ============================================================
pause
