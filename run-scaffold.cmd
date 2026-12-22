@echo off
rem SPDX-License-Identifier: MIT
setlocal
pushd "%~dp0" || exit /b 1
set "RESULT=1"
if defined JAVA_HOME (
    "%JAVA_HOME%\bin\java.exe" -version >nul 2>&1
) else (
    java -version >nul 2>&1
)
if errorlevel 1 (
    echo Java was not found. Install JDK 25 and set JAVA_HOME, then run this file again.
    goto finish
)
where mvn.cmd >nul 2>&1
if errorlevel 1 (
    call "%~dp0mvnw.cmd" -Porders javafx:run %*
) else (
    call mvn.cmd -Porders javafx:run %*
)
set "RESULT=%ERRORLEVEL%"
:finish
popd
if not "%RESULT%"=="0" (
    echo.
    echo Startup failed. Read the error above. Press a key to close.
    if /I not "%PLUS_NO_PAUSE%"=="1" pause >nul
)
exit /b %RESULT%
