@echo off
setlocal

set "PROJECT_DIR=%~dp0.."
set "SDK=%LOCALAPPDATA%\Android\Sdk"
set "EMULATOR=%SDK%\emulator\emulator.exe"
set "ADB=%SDK%\platform-tools\adb.exe"
set "AVD_NAME=UniversalMedia_TV_1080p_API36"
set "SERIAL=emulator-5554"
set "APK=%PROJECT_DIR%\app\build\outputs\apk\debug\app-debug.apk"
set "PACKAGE=app.universalmedia.androidtv"
set "ACTIVITY=%PACKAGE%/.MainActivity"

if not exist "%EMULATOR%" (
  echo Android emulator not found: "%EMULATOR%"
  exit /b 1
)

if not exist "%ADB%" (
  echo ADB not found: "%ADB%"
  exit /b 1
)

if not exist "%APK%" (
  echo Debug APK not found.
  echo Build it first from android-tv-applet:
  echo   gradlew.bat assembleDebug
  exit /b 1
)

echo Starting Android TV emulator: %AVD_NAME%
"%ADB%" start-server >nul
"%ADB%" devices | findstr /C:"%SERIAL%	device" >nul
if errorlevel 1 (
  start "Universal Media Android TV Emulator" "%EMULATOR%" -avd "%AVD_NAME%"
) else (
  echo Emulator is already connected.
)

echo Waiting for emulator boot...
for /l %%i in (1,1,90) do (
  "%ADB%" devices | findstr /C:"%SERIAL%	device" >nul
  if not errorlevel 1 (
    for /f "usebackq delims=" %%b in (`"%ADB%" -s %SERIAL% shell getprop sys.boot_completed 2^>nul`) do (
      if "%%b"=="1" goto booted
    )
  )
  timeout /t 2 /nobreak >nul
)

echo Timed out waiting for emulator boot.
exit /b 1

:booted
echo Installing APK...
"%ADB%" -s %SERIAL% install -r "%APK%"
if errorlevel 1 exit /b 1

echo Opening Universal Media applet...
"%ADB%" -s %SERIAL% shell am force-stop %PACKAGE% >nul
"%ADB%" -s %SERIAL% shell am start -W %ACTIVITY%
if errorlevel 1 exit /b 1

echo.
echo Done. Click inside the emulator window, then use Enter/Esc/arrows or the emulator D-pad.
endlocal
