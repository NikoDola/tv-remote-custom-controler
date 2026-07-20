@echo off
setlocal
title TV Key Remote - Installer

set ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe
set APK=%~dp0TVKeyRemote.apk
if not exist "%APK%" set APK=%~dp0app\build\outputs\apk\debug\app-debug.apk

echo ============================================================
echo   TV Key Remote - install on your Sony TV over Wi-Fi
echo ============================================================
echo.
if not exist "%ADB%" (
    echo ERROR: adb.exe was not found at %ADB%
    echo Install Android platform-tools first.
    pause
    exit /b 1
)
if not exist "%APK%" (
    echo ERROR: the app file was not found.
    echo Build it first: open this folder in a terminal and run  gradlew.bat assembleDebug
    pause
    exit /b 1
)

echo Your TV and this PC must be on the same Wi-Fi network.
echo Find the TV's IP address:  Settings ^> Network ^& Internet ^> (your network)
echo.
set /p TVIP=Type the TV's IP address (example 192.168.1.23) and press Enter:

echo.
echo Connecting to %TVIP% ...
"%ADB%" connect %TVIP%:5555
echo.
echo IMPORTANT: If the TV shows an "Allow USB debugging?" question,
echo select "Always allow from this computer" and press OK, then wait a moment.
echo.
pause

echo Installing the app (this can take a minute) ...
"%ADB%" -s %TVIP%:5555 install -r "%APK%"
echo.
echo If you see "Success" above: done!
echo On the TV, open the app "TV Key Remote" and follow the Enable step.
echo.
pause
