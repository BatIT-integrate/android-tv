@echo off
set "SDK=%LOCALAPPDATA%\Android\Sdk"
set "ADB=%SDK%\platform-tools\adb.exe"
if not defined SERIAL set "SERIAL=2525013067"
set "PACKAGE=app.universalmedia.androidtv"
set "ACTIVITY=%PACKAGE%/.MainActivity"

if not exist "%ADB%" (
  echo ADB not found: "%ADB%"
  exit /b 1
)
