@echo off
setlocal
cd /d "%~dp0"
where java >nul 2>&1
if errorlevel 1 (
  echo Java 21 or newer is required. Install a JDK and reopen your terminal.
  pause
  exit /b 1
)
where mvn >nul 2>&1
if errorlevel 1 (
  echo Maven 3.9 or newer is required. Add its bin folder to PATH.
  pause
  exit /b 1
)
call mvn javafx:run
if errorlevel 1 (
  echo ParkIN could not start. Review the Maven message above.
  pause
  exit /b 1
)
