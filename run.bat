@echo off
setlocal
set "PROJECT=%~dp0"
set "MODE=build"
if "%~1"=="" set "MODE=test"
if /i "%~1"=="test" set "MODE=test"
if /i "%~1"=="doc" set "MODE=doc"

powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%PROJECT%build.ps1" -Mode "%MODE%"
if errorlevel 1 exit /b 1
if /i not "%MODE%"=="build" exit /b 0
if /i "%~1"=="build" exit /b 0

java -cp "%PROJECT%build\classes;%PROJECT%build\parser-runtime.jar" variant26.Main %*
exit /b %errorlevel%
