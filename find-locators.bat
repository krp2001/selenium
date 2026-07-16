@echo off
REM ===================================================================
REM  find-locators.bat  -  runs the dev.LocatorDumper helper.
REM  Opens Chrome so you can log in and list any page's elements.
REM  Just double-click this file. (Dev tool - not part of the tests.)
REM ===================================================================

REM Run from this script's own folder (the project root)
cd /d "%~dp0"

REM Location of the Maven that was installed for this project
set "MVN=%USERPROFILE%\apache-maven\apache-maven-3.9.9\bin\mvn.cmd"

echo.
echo [1/3] Compiling the project...
call "%MVN%" -q test-compile
if errorlevel 1 goto :error

echo [2/3] Gathering libraries...
call "%MVN%" -q dependency:build-classpath -Dmdep.outputFile=target\deps-cp.txt
if errorlevel 1 goto :error

REM Read the (single-line) dependency classpath into DEPS
for /f "usebackq delims=" %%c in ("target\deps-cp.txt") do set "DEPS=%%c"

echo [3/3] Launching the Locator Dumper (Chrome will open)...
echo.
java -cp "target\test-classes;%DEPS%" dev.LocatorDumper
goto :end

:error
echo.
echo Something went wrong during setup. Scroll up to see the error.

:end
echo.
pause
