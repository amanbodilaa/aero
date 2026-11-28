@echo off
setlocal enabledelayedexpansion

if not exist out-test mkdir out-test

echo Compiling test classes...
dir /s /b test\*.java > test_sources.txt
javac -encoding UTF-8 -d out-test -cp "out;lib/*" @test_sources.txt
set COMPILE_STATUS=%ERRORLEVEL%
del test_sources.txt

if %COMPILE_STATUS% neq 0 (
    echo [ERROR] Test compilation failed with code %COMPILE_STATUS%
    exit /b %COMPILE_STATUS%
)

echo.
echo ========================================================
echo   Running JUnit 5 Test Suite for Aero JDBC Console
echo ========================================================
java -Dfile.encoding=UTF-8 -cp "out;out-test;lib/*" org.junit.platform.console.ConsoleLauncher --scan-class-path --disable-banner --details=tree %*
