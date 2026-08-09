@echo off
setlocal
call "%~dp0tv-env.cmd" || exit /b 1
"%ADB%" -s %SERIAL% shell am force-stop %PACKAGE%
"%ADB%" -s %SERIAL% shell am start -W %ACTIVITY%
endlocal
