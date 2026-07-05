@echo off
title LuxeStay Hotel Reservation System - Startup
color 0A

echo.
echo  ================================================
echo   LuxeStay Hotel Reservation System
echo   CodeAlpha Internship Project
echo  ================================================
echo.

:: ─── Check and Fix JAVA_HOME ─────────────────────────────────────
if not exist "%JAVA_HOME%\bin\java.exe" (
    echo [INFO] Current JAVA_HOME is invalid or not set: "%JAVA_HOME%"
    echo [INFO] Attempting to auto-detect installed Java...
    if exist "C:\Program Files\Java\latest\jdk-26\bin\java.exe" (
        set "JAVA_HOME=C:\Program Files\Java\latest\jdk-26"
        echo [OK] Set JAVA_HOME to: C:\Program Files\Java\latest\jdk-26
    ) else (
        echo [WARNING] Could not find JDK at C:\Program Files\Java\latest\jdk-26
    )
) else (
    echo [OK] Using JAVA_HOME: "%JAVA_HOME%"
)
echo.

:: ─── Try to find Maven ───────────────────────────────────────────
set MVN_CMD=

:: Check local project Maven first
if exist "%~dp0.maven\apache-maven-3.9.6\bin\mvn.cmd" (
    set "MVN_CMD=%~dp0.maven\apache-maven-3.9.6\bin\mvn.cmd"
    goto :found_mvn
)

:: Check standard PATH
where mvn >nul 2>&1
if %ERRORLEVEL% == 0 (
    set MVN_CMD=mvn
    goto :found_mvn
)

:: Check common user Maven locations
for %%d in (
    "C:\Users\%USERNAME%\Downloads\Maven\apache-maven-3.9.11-bin\apache-maven-3.9.11\bin\mvn.cmd"
    "C:\Users\%USERNAME%\Downloads\Maven\apache-maven-3.9.9\bin\mvn.cmd"
    "C:\Program Files\Apache\maven\bin\mvn.cmd"
    "C:\maven\bin\mvn.cmd"
    "D:\maven\bin\mvn.cmd"
    "C:\tools\maven\bin\mvn.cmd"
) do (
    if exist %%d (
        set MVN_CMD=%%d
        goto :found_mvn
    )
)

echo [ERROR] Maven not found!
echo.
echo Please do one of the following:
echo   1. Add Maven to your system PATH
echo   2. Set MVN_CMD variable in this script to your mvn.cmd path
echo.
echo Download Maven: https://maven.apache.org/download.cgi
echo.
pause
exit /b 1

:found_mvn
echo [OK] Maven found: %MVN_CMD%
echo.

:: ─── Start Spring Boot ────────────────────────────────────────────
echo [1/2] Building and starting Spring Boot backend...
echo       This may take 30-60 seconds on first run (downloading dependencies)
echo.

"%MVN_CMD%" spring-boot:run -f "%~dp0hotel-backend\pom.xml"

echo.
echo [DONE] Backend stopped.
pause
