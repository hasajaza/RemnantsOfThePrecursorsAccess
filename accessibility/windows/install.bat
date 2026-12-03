@echo off
rem Remnants of the Precursors Accessibility Mod - installer.
rem Copies the game to your user folder (no administrator rights needed)
rem and creates shortcuts on the desktop and in the Start menu.
setlocal
set "SRC=%~dp0"
set "DEST=%LOCALAPPDATA%\Remnants Accessible"

if /i "%SRC%"=="%DEST%\" (
    echo The game is already installed in this folder.
    goto shortcuts
)
echo Installing Remnants of the Precursors Accessibility Mod.
echo Destination: %DEST%
echo Copying files, this can take a minute.
robocopy "%SRC%." "%DEST%" /E /NFL /NDL /NJH /NJS /NP /XF install.bat >nul
if errorlevel 8 (
    echo Copying failed. Check that there is enough free disk space, then try again.
    pause
    exit /b 1
)

:shortcuts
echo Creating shortcuts.
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "$s = New-Object -ComObject WScript.Shell;" ^
  "$targets = @([Environment]::GetFolderPath('Desktop'), (Join-Path ([Environment]::GetFolderPath('Programs')) 'Remnants Accessible'));" ^
  "New-Item -ItemType Directory -Force -Path $targets[1] | Out-Null;" ^
  "foreach ($t in $targets) {" ^
  "  $l = $s.CreateShortcut((Join-Path $t 'Remnants of the Precursors Accessible.lnk'));" ^
  "  $l.TargetPath = Join-Path $env:LOCALAPPDATA 'Remnants Accessible\Remnants Accessible.bat';" ^
  "  $l.WorkingDirectory = Join-Path $env:LOCALAPPDATA 'Remnants Accessible';" ^
  "  $l.IconLocation = Join-Path $env:LOCALAPPDATA 'Remnants Accessible\rotp.ico';" ^
  "  $l.WindowStyle = 7;" ^
  "  $l.Description = 'Remnants of the Precursors with screen reader support';" ^
  "  $l.Save() }"
if errorlevel 1 (
    echo The shortcuts could not be created. You can still start the game with
    echo "Remnants Accessible.bat" in %DEST%.
) else (
    echo Shortcuts created on the desktop and in the Start menu, named
    echo Remnants of the Precursors Accessible.
)
echo Installation finished. To remove the game later, run uninstall.bat in %DEST%.
pause
endlocal
