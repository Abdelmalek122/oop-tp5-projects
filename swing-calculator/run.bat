@echo off
setlocal
cd /d "%~dp0"
call "%~dp0mvnw.cmd" -q compile exec:java
set "APP_EXIT=%ERRORLEVEL%"
if not "%APP_EXIT%"=="0" (
    echo.
    echo Calculator stopped with exit code %APP_EXIT%.
    pause
)
exit /b %APP_EXIT%
