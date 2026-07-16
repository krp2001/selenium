@echo off
REM ===================================================================
REM  run-scenario2.bat  -  runs ONLY Scenario 2 (Canvas events) live.
REM  Just double-click. Chrome opens; approve Duo once when prompted.
REM ===================================================================
cd /d "%~dp0"
set "MVN=%USERPROFILE%\apache-maven\apache-maven-3.9.9\bin\mvn.cmd"

echo Running Scenario 2 only (Chrome will open; approve Duo once)...
echo.
call "%MVN%" clean test "-DsuiteFile=src/test/resources/testng-scenario2.xml"

echo.
echo ============================================================
echo Done. Check:  reports\AutomationReport.html
echo               Screenshots\Scenario2_CanvasEvents\
echo ============================================================
pause
