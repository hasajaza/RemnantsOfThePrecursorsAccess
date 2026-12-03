@echo off
rem Remnants of the Precursors Accessibility Mod - uninstaller.
rem Saved games (*.rotp) are copied to Documents\Remnants Accessible saves first.
setlocal
set "DEST=%LOCALAPPDATA%\Remnants Accessible"

rem Run from a temporary copy so the game folder can be deleted.
if /i not "%~1"=="--from-temp" (
    copy /y "%~f0" "%TEMP%\remnants-accessible-uninstall.bat" >nul
    "%TEMP%\remnants-accessible-uninstall.bat" --from-temp
    exit /b
)

echo Removing Remnants of the Precursors Accessibility Mod.
if exist "%DEST%\*.rotp" (
    set "SAVES=%USERPROFILE%\Documents\Remnants Accessible saves"
    call :keepsaves
)
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "Remove-Item -Force -ErrorAction SilentlyContinue (Join-Path ([Environment]::GetFolderPath('Desktop')) 'Remnants of the Precursors Accessible.lnk');" ^
  "Remove-Item -Recurse -Force -ErrorAction SilentlyContinue (Join-Path ([Environment]::GetFolderPath('Programs')) 'Remnants Accessible')"
if exist "%DEST%" rmdir /s /q "%DEST%"
if exist "%DEST%" (
    echo Some files could not be removed. Close the game and run uninstall again.
) else (
    echo The game has been removed.
)
pause
endlocal
(goto) 2>nul & del "%~f0"

:keepsaves
mkdir "%SAVES%" 2>nul
copy /y "%DEST%\*.rotp" "%SAVES%" >nul
echo Your saved games were copied to %SAVES%.
exit /b
