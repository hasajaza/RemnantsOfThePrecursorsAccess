@echo off
rem Remnants of the Precursors Accessibility Mod - start the game and record a log.
rem Use this when reporting a problem: send accessibility-run.log and accessibility-speech.log.
cd /d "%~dp0"
if not exist "%~dp0jre\bin\java.exe" (
    echo The jre folder is missing. Unpack the whole zip file again, then run this file.
    pause
    exit /b 1
)
echo Starting the game with logging. This window closes when the game ends.
echo The log is written to accessibility-run.log in the game folder.
"%~dp0jre\bin\java.exe" -Xmx3072m "-Djava.library.path=%~dp0." -Drotp.access.debug=true -jar "%~dp0Remnants.jar" arg1 log > "%~dp0accessibility-run.log" 2>&1
