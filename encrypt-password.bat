@echo off
REM ===================================================================
REM  encrypt-password.bat  -  encrypts a password for the Login sheet.
REM  1. Set your secret key once (any passphrase you choose):
REM        setx NEU_CIPHER_KEY "your-secret-passphrase"
REM     then OPEN A NEW terminal/window so it takes effect.
REM  2. Run:   encrypt-password.bat "your-NEU-password"
REM  3. Paste the printed  enc:...  value into the Login sheet Password cell.
REM  (The same NEU_CIPHER_KEY must be set when you run the tests.)
REM ===================================================================
cd /d "%~dp0"
set "MVN=%USERPROFILE%\apache-maven\apache-maven-3.9.9\bin\mvn.cmd"

if "%NEU_CIPHER_KEY%"=="" (
  echo NEU_CIPHER_KEY is not set. Run:  setx NEU_CIPHER_KEY "your-passphrase"
  echo Then open a NEW window and try again.
  pause
  goto :eof
)

call "%MVN%" -q test-compile
call "%MVN%" -q dependency:build-classpath -Dmdep.outputFile=target\deps-cp.txt
for /f "usebackq delims=" %%c in ("target\deps-cp.txt") do set "DEPS=%%c"
java -cp "target\test-classes;%DEPS%" utils.CredentialCipher %*
pause
