@echo off
setlocal enabledelayedexpansion

if not exist out mkdir out
if not exist filestore mkdir filestore
if not exist exports mkdir exports
if not exist outbox mkdir outbox
if not exist logs mkdir logs

echo Compiling Aero JDBC Console application...
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -d out -cp "lib/*" @sources.txt
set COMPILE_STATUS=%ERRORLEVEL%
del sources.txt

if %COMPILE_STATUS% equ 0 (
    echo [OK] Compilation successful. Output in out\
) else (
    echo [ERROR] Compilation failed with code %COMPILE_STATUS%
    exit /b %COMPILE_STATUS%
)
