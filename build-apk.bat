@echo off
echo Building Smart Media Timer APK...
echo.

REM Clean previous builds
echo Cleaning previous builds...
gradlew.bat clean

REM Build release APK
echo Building release APK...
gradlew.bat assembleRelease

echo.
echo Build completed!
echo APK file location: app\build\outputs\apk\release\app-release.apk
echo.
pause 