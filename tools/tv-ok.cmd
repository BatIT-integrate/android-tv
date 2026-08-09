@echo off
setlocal
call "%~dp0tv-env.cmd" || exit /b 1
"%ADB%" -s %SERIAL% shell input keyevent KEYCODE_DPAD_CENTER
endlocal
