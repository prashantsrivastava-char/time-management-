@echo off
setlocal EnableExtensions
title EduTime - Time Management for Educational Institutions

set "PROJECT_DIR=%~dp0"
if "%PROJECT_DIR:~-1%"=="\" set "PROJECT_DIR=%PROJECT_DIR:~0,-1%"
cd /d "%PROJECT_DIR%"

echo.
echo ========================================================================
echo   Starting Time Management for Educational Institutions
echo ========================================================================
echo.

REM ------------------------------------------------------------------------
REM 1. Ensure .env configuration exists
REM ------------------------------------------------------------------------
if not exist "%PROJECT_DIR%\.env" (
    echo [ERROR] Configuration file ".env" was not found!
    echo.
    echo Please double-click "setup.bat" first to configure your MySQL
    echo database connection and startup mode.
    echo.
    if not defined EDUTIME_NO_PAUSE pause
    exit /b 1
)

REM ------------------------------------------------------------------------
REM 2. Load .env values safely without echoing secrets
REM ------------------------------------------------------------------------
for /f "usebackq eol=# tokens=1* delims==" %%A in ("%PROJECT_DIR%\.env") do (
    if not "%%A"=="" (
        set "%%A=%%B"
    )
)

REM ------------------------------------------------------------------------
REM 3. Resolve Java JDK cleanly
REM ------------------------------------------------------------------------
call :resolve_java
if errorlevel 1 (
    echo [ERROR] Java JDK 21 or newer was not found.
    echo Please run setup.bat or install JDK 21+ and try again.
    echo.
    if not defined EDUTIME_NO_PAUSE pause
    exit /b 1
)

REM ------------------------------------------------------------------------
REM 4. Check Maven Wrapper
REM ------------------------------------------------------------------------
if not exist "%PROJECT_DIR%\mvnw.cmd" (
    echo [ERROR] mvnw.cmd is missing from "%PROJECT_DIR%".
    if not defined EDUTIME_NO_PAUSE pause
    exit /b 1
)

REM ------------------------------------------------------------------------
REM 5. Check MySQL port 3306 and Web port 8080
REM ------------------------------------------------------------------------
netstat -ano | findstr ":3306 " | findstr "LISTENING" >nul 2>&1
if errorlevel 1 (
    echo [WARNING] MySQL does not appear to be running on port 3306.
    echo           If startup fails, open Windows Services and start "MySQL80".
    echo.
)

netstat -ano | findstr ":8080 " | findstr "LISTENING" >nul 2>&1
if not errorlevel 1 (
    echo [ERROR] Port 8080 is already in use by another application!
    echo         Close the other application or stop the previous EduTime instance,
    echo         then double-click run.bat again.
    echo.
    if not defined EDUTIME_NO_PAUSE pause
    exit /b 1
)

echo [INFO] Java JDK: "%JAVA_HOME%"
if "%JAVA_HOME%"=="" echo [INFO] Java executable: "%JAVA_BIN%"
echo [INFO] Active Spring Profile: %SPRING_PROFILES_ACTIVE%
echo.
echo   Once started, open your browser to:
echo     http://localhost:8080/login
echo.
if /i "%SPRING_PROFILES_ACTIVE%"=="dev" (
    echo   Demo Mode ^(dev^) Sample Accounts ^(Password: DemoPass@2026^):
    echo     Admin   : admin.demo@edutime.local
    echo     Faculty : priya.nair@edutime.local
    echo     Student : aarav.sharma@edutime.local
    echo.
)
echo   Keep this window open while using the app.
echo   Press Ctrl+C to stop the server safely.
echo ========================================================================
echo.

if exist "%PROJECT_DIR%\target\edu-time-management-1.0.0.jar" (
    echo [INFO] Launching packaged application JAR...
    "%JAVA_BIN%" -jar "%PROJECT_DIR%\target\edu-time-management-1.0.0.jar"
) else (
    echo [INFO] Packaged JAR not found; compiling and running via Maven Wrapper...
    call "%PROJECT_DIR%\mvnw.cmd" spring-boot:run
)

set "EXIT_CODE=%errorlevel%"
if not "%EXIT_CODE%"=="0" (
    echo.
    echo [ERROR] The application stopped with exit code %EXIT_CODE%.
    echo         Check the messages above ^(for example, MySQL password or service status^).
    echo.
    if not defined EDUTIME_NO_PAUSE pause
)
exit /b %EXIT_CODE%

:resolve_java
set "JAVA_BIN="
if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\java.exe" (
        set "JAVA_BIN=%JAVA_HOME%\bin\java.exe"
        set "PATH=%JAVA_HOME%\bin;%PATH%"
        exit /b 0
    )
)
for /d %%D in ("C:\Program Files\Java\jdk-*") do (
    if exist "%%~fD\bin\java.exe" (
        set "JAVA_HOME=%%~fD"
        set "JAVA_BIN=%%~fD\bin\java.exe"
        set "PATH=%%~fD\bin;%PATH%"
        exit /b 0
    )
)
for /d %%D in ("C:\Program Files\Eclipse Adoptium\jdk-*") do (
    if exist "%%~fD\bin\java.exe" (
        set "JAVA_HOME=%%~fD"
        set "JAVA_BIN=%%~fD\bin\java.exe"
        set "PATH=%%~fD\bin;%PATH%"
        exit /b 0
    )
)
where java >nul 2>&1
if not errorlevel 1 (
    for /f "delims=" %%J in ('where java 2^>nul') do (
        if not defined JAVA_BIN set "JAVA_BIN=%%J"
    )
    exit /b 0
)
exit /b 1
