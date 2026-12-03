@echo off
rem Remnants of the Precursors Accessibility Mod - start the game.
rem Uses the Java runtime in the jre folder and loads UniversalSpeech.dll from this folder.
cd /d "%~dp0"
if not exist "%~dp0jre\bin\javaw.exe" (
    echo The jre folder is missing. Unpack the whole zip file again, then run this file.
    pause
    exit /b 1
)
start "" "%~dp0jre\bin\javaw.exe" -Xmx3072m "-Djava.library.path=%~dp0." -jar "%~dp0Remnants.jar" arg1
