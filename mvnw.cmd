@REM Licensed to the Apache Software Foundation (ASF) under one
@REM or more contributor license agreements.
@echo off
setlocal enabledelayedexpansion

set "MAVEN_PROJECTBASEDIR=%~dp0"
if "%MAVEN_PROJECTBASEDIR:~-1%"=="\" set "MAVEN_PROJECTBASEDIR=%MAVEN_PROJECTBASEDIR:~0,-1%"

set "WRAPPER_PROPS=%MAVEN_PROJECTBASEDIR%\.mvn\wrapper\maven-wrapper.properties"
for /f "usebackq tokens=1,2 delims==" %%A in ("%WRAPPER_PROPS%") do (
    if "%%A"=="distributionUrl" set "DIST_URL=%%B"
)

if "%USERPROFILE%"=="" set "USERPROFILE=%HOMEDRIVE%%HOMEPATH%"
set "M2_WRAPPER_DIR=%USERPROFILE%\.m2\wrapper\dists\apache-maven-3.9.9"
set "MVN_CMD=%M2_WRAPPER_DIR%\apache-maven-3.9.9\bin\mvn.cmd"

if not exist "%MVN_CMD%" (
    echo Downloading Apache Maven 3.9.9 from %DIST_URL%...
    if not exist "%M2_WRAPPER_DIR%" mkdir "%M2_WRAPPER_DIR%"
    set "ZIP_FILE=%M2_WRAPPER_DIR%\apache-maven-3.9.9-bin.zip"
    powershell -NoProfile -ExecutionPolicy Bypass -Command "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -Uri '%DIST_URL%' -OutFile '!ZIP_FILE!'; Expand-Archive -Path '!ZIP_FILE!' -DestinationPath '%M2_WRAPPER_DIR%' -Force; Remove-Item '!ZIP_FILE!' -Force"
    if errorlevel 1 (
        echo Failed to download or extract Maven.
        exit /b 1
    )
)

call "%MVN_CMD%" %*
exit /b %errorlevel%
