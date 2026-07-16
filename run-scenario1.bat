@echo off
REM ===================================================================
REM  run-scenario1.bat  -  runs ONLY Scenario 1 (Transcript) live.
REM  Use this for your first validation run. Just double-click.
REM  Chrome opens; approve Duo once when prompted.
REM ===================================================================
cd /d "%~dp0"
set "MVN=%USERPROFILE%\apache-maven\apache-maven-3.9.9\bin\mvn.cmd"

echo Running Scenario 1 only (Chrome will open; approve Duo once)...
echo.
call "%MVN%" clean test "-DsuiteFile=src/test/resources/testng-scenario1.xml"

echo.
echo ============================================================
echo Done. Check these:
echo   Report      : reports\AutomationReport.html
echo   Screenshots : Screenshots\Scenario1_Transcript\
echo   Saved PDF   : output-pdfs\
echo ============================================================
pause
