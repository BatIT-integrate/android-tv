@echo off
setlocal

set "SDK=%LOCALAPPDATA%\Android\Sdk"
set "SDKMANAGER=%SDK%\cmdline-tools\latest\bin\sdkmanager.bat"
set "AVDMANAGER=%SDK%\cmdline-tools\latest\bin\avdmanager.bat"
set "EMULATOR=%SDK%\emulator\emulator.exe"
set "AVD_NAME=UniversalMedia_TV_1080p_API36"
set "PACKAGE=system-images;android-36;android-tv;x86_64"

if not exist "%SDKMANAGER%" (
  echo sdkmanager not found: %SDKMANAGER%
  exit /b 1
)

if not exist "%AVDMANAGER%" (
  echo avdmanager not found: %AVDMANAGER%
  exit /b 1
)

echo Installing Android TV system image: %PACKAGE%
call "%SDKMANAGER%" "%PACKAGE%"
if errorlevel 1 exit /b %errorlevel%

echo Ensuring AVD exists: %AVD_NAME%
"%EMULATOR%" -list-avds | findstr /x "%AVD_NAME%" >nul
if not errorlevel 1 (
  echo AVD already exists: %AVD_NAME%
  exit /b 0
)

echo no | call "%AVDMANAGER%" create avd --name "%AVD_NAME%" --package "%PACKAGE%" --device "tv_1080p" --force
if errorlevel 1 exit /b %errorlevel%

echo Created AVD: %AVD_NAME%
