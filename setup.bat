@echo off
setlocal EnableExtensions
title EduTime - Windows Setup Wizard

set "PROJECT_DIR=%~dp0"
if "%PROJECT_DIR:~-1%"=="\" set "PROJECT_DIR=%PROJECT_DIR:~0,-1%"
cd /d "%PROJECT_DIR%"

echo.
echo ========================================================================
echo   Time Management for Educational Institutions - Windows Setup Wizard
echo ========================================================================
echo.
echo This assistant checks Java, Maven Wrapper, and MySQL 8, and safely
echo creates your local .env configuration file without overwriting data.
echo.

REM ------------------------------------------------------------------------
REM 1. Check Java (JDK 21+)
REM ------------------------------------------------------------------------
echo [1/4] Checking Java JDK...
call :resolve_java
if not errorlevel 1 goto :java_ok
echo.
echo [ERROR] Java JDK 21 or newer was not found on this computer.
echo Please install JDK 21+ from https://adoptium.net/ or Oracle JDK,
echo then reopen and run setup.bat again.
echo.
pause
exit /b 1

:java_ok
echo [OK] Using Java at: "%JAVA_BIN%"
"%JAVA_BIN%" -version
echo.

REM ------------------------------------------------------------------------
REM 2. Check Maven Wrapper & pom.xml
REM ------------------------------------------------------------------------
echo [2/4] Checking Maven Wrapper...
if not exist "%PROJECT_DIR%\mvnw.cmd" (
    echo [ERROR] mvnw.cmd not found in "%PROJECT_DIR%".
    echo Please make sure you extracted the complete project folder.
    pause
    exit /b 1
)
if not exist "%PROJECT_DIR%\pom.xml" (
    echo [ERROR] pom.xml not found in "%PROJECT_DIR%".
    pause
    exit /b 1
)

set "MAVEN_CACHE=%USERPROFILE%\.m2\wrapper\dists\apache-maven-3.9.9\apache-maven-3.9.9\bin\mvn.cmd"
if exist "%MAVEN_CACHE%" (
    echo [OK] Apache Maven 3.9.9 wrapper cache is ready.
    goto :check_mysql
)

where mvn >nul 2>&1
if not errorlevel 1 (
    echo [OK] System Maven found on PATH; mvnw.cmd is also ready.
    goto :check_mysql
)

echo [INFO] Maven 3.9.9 is not cached yet.
set "DL_MVN=Y"
set /p "DL_MVN=Download Apache Maven 3.9.9 via mvnw.cmd now? [Y/n]: "
if /i "%DL_MVN%"=="n" goto :check_mysql
call "%PROJECT_DIR%\mvnw.cmd" -version
if errorlevel 1 (
    echo [WARN] Could not download Maven now. Check internet access before running run.bat.
)

REM ------------------------------------------------------------------------
REM 3. Check MySQL 8
REM ------------------------------------------------------------------------
:check_mysql
echo.
echo [3/4] Checking MySQL 8 installation and port 3306...
set "MYSQL_EXE="
where mysql >nul 2>&1
if not errorlevel 1 (
    for /f "delims=" %%M in ('where mysql 2^>nul') do (
        if not defined MYSQL_EXE set "MYSQL_EXE=%%M"
    )
)
if not defined MYSQL_EXE (
    if exist "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" (
        set "MYSQL_EXE=C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
    )
)
if defined MYSQL_EXE (
    echo [OK] Found MySQL client: "%MYSQL_EXE%"
    "%MYSQL_EXE%" --version
) else (
    echo [WARN] mysql.exe was not found in standard folders.
    echo        Make sure MySQL Server 8.0 is installed on this PC or via Docker.
)

netstat -ano | findstr ":3306 " | findstr "LISTENING" >nul 2>&1
if errorlevel 1 (
    echo [WARN] MySQL does not appear to be listening on port 3306 right now.
    echo        Open Windows Services and start "MySQL80" before running run.bat.
) else (
    echo [OK] MySQL server is listening on port 3306.
)
echo.

REM ------------------------------------------------------------------------
REM 4. Safely Configure .env (never overwrite without explicit confirmation)
REM ------------------------------------------------------------------------
echo [4/4] Configuring local .env settings...
if not exist "%PROJECT_DIR%\.env" goto :prompt_env

echo [INFO] An existing .env file was found at "%PROJECT_DIR%\.env".
echo        Existing settings and passwords will NOT be overwritten automatically.
set "RECONF=K"
set /p "RECONF=Keep existing .env or reconfigure it? [K=Keep / R=Reconfigure] (default K): "
if /i "%RECONF%"=="R" goto :prompt_env
echo [OK] Keeping your existing .env file unchanged.
goto :verify_build

:prompt_env
echo.
echo Please enter your local MySQL 8 credentials.
echo (Your password is stored only in .env, which is ignored by Git.)
echo.
set "CFG_DB_USER=root"
set "INPUT_DB_USER="
set /p "INPUT_DB_USER=MySQL Username [default: root]: "
if not "%INPUT_DB_USER%"=="" set "CFG_DB_USER=%INPUT_DB_USER%"

call :read_masked "Enter MySQL Password (input hidden): " CFG_DB_PASS
if "%CFG_DB_PASS%"=="" (
    echo [WARN] Empty MySQL password entered. Proceeding; update .env if your MySQL user requires a password.
)

echo.
echo Choose startup mode:
echo   [1] Development Demo Mode (recommended for evaluation - seeds sample data ^& demo logins)
echo   [2] Clean Production Mode (empty database + creates your custom Admin account)
set "MODE_CHOICE=1"
set "INPUT_MODE="
set /p "INPUT_MODE=Select mode [1 or 2, default 1]: "
if "%INPUT_MODE%"=="2" set "MODE_CHOICE=2"

set "CFG_PROFILE=dev"
set "CFG_ADMIN_EMAIL="
set "CFG_ADMIN_NAME=System Administrator"
set "CFG_ADMIN_PASS="

if not "%MODE_CHOICE%"=="2" goto :write_env

set "CFG_PROFILE=prod"
echo.
set /p "CFG_ADMIN_EMAIL=Initial Admin Email (e.g. admin@institution.edu): "
set "INPUT_ADMIN_NAME="
set /p "INPUT_ADMIN_NAME=Initial Admin Name [default: System Administrator]: "
if not "%INPUT_ADMIN_NAME%"=="" set "CFG_ADMIN_NAME=%INPUT_ADMIN_NAME%"
call :read_masked "Initial Admin Password (min 8 characters, input hidden): " CFG_ADMIN_PASS

:write_env
set "EDUTIME_ENV_PATH=%PROJECT_DIR%\.env"
powershell -NoProfile -Command "$lines = @('# Local configuration generated by setup.bat (ignored by Git)', 'DB_URL=jdbc:mysql://localhost:3306/edu_time_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC', ('DB_USERNAME=' + $env:CFG_DB_USER), ('DB_PASSWORD=' + $env:CFG_DB_PASS), ('SPRING_PROFILES_ACTIVE=' + $env:CFG_PROFILE), ('APP_BOOTSTRAP_ADMIN_EMAIL=' + $env:CFG_ADMIN_EMAIL), ('APP_BOOTSTRAP_ADMIN_PASSWORD=' + $env:CFG_ADMIN_PASS), ('APP_BOOTSTRAP_ADMIN_NAME=' + $env:CFG_ADMIN_NAME), 'APP_ATTENDANCE_MIN_PERCENTAGE=75.0', 'APP_ATTENDANCE_COUNT_LATE_AS_PRESENT=true', 'APP_COOKIE_SECURE=false'); [IO.File]::WriteAllLines($env:EDUTIME_ENV_PATH, $lines, [Text.UTF8Encoding]::new($false))"
if errorlevel 1 (
    echo [ERROR] Failed to write "%PROJECT_DIR%\.env".
    set "CFG_DB_PASS="
    set "CFG_ADMIN_PASS="
    if not defined EDUTIME_NO_PAUSE pause
    exit /b 1
)

set "EDUTIME_ENV_PATH="
set "CFG_DB_PASS="
set "CFG_ADMIN_PASS="

echo [OK] Saved local configuration to "%PROJECT_DIR%\.env".

:verify_build
echo.
set "RUN_TESTS=N"
set /p "RUN_TESTS=Run the isolated automated test suite now to verify everything? [y/N]: "
if /i not "%RUN_TESTS%"=="y" goto :setup_done
echo Running .\mvnw.cmd test ...
call "%PROJECT_DIR%\mvnw.cmd" test -B
if errorlevel 1 (
    echo.
    echo [WARN] Tests reported an issue. Review the output above.
    pause
    exit /b 1
)
echo [OK] All automated tests passed!

:setup_done
echo.
echo ========================================================================
echo   Setup Complete!
echo   Next step: Double-click run.bat to start the application.
echo   Then open: http://localhost:8080/login
echo ========================================================================
echo.
if not defined EDUTIME_NO_PAUSE pause
exit /b 0

:resolve_java
set "JAVA_BIN="
if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\java.exe" (
        set "JAVA_BIN=%JAVA_HOME%\bin\java.exe"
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

:read_masked
set "EDUTIME_MASK_PROMPT=%~1"
set "MASK_VAR=%~2"
set "EDUTIME_MASK_OUT=%TEMP%\edutime_mask_%RANDOM%.tmp"
powershell -NoProfile -Command "if ([Console]::IsInputRedirected) { Write-Host -NoNewline $env:EDUTIME_MASK_PROMPT; $v = [Console]::In.ReadLine() } else { $s = Read-Host -Prompt $env:EDUTIME_MASK_PROMPT -AsSecureString; $v = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($s)) }; [IO.File]::WriteAllText($env:EDUTIME_MASK_OUT, [string]$v, [Text.UTF8Encoding]::new($false))"
set "MASK_RESULT="
if exist "%EDUTIME_MASK_OUT%" (
    set /p "MASK_RESULT="<"%EDUTIME_MASK_OUT%"
    del /f /q "%EDUTIME_MASK_OUT%" >nul 2>&1
)
set "%MASK_VAR%=%MASK_RESULT%"
set "MASK_RESULT="
set "EDUTIME_MASK_PROMPT="
set "EDUTIME_MASK_OUT="
exit /b 0
