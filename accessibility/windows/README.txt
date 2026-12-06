Remnants of the Precursors Accessibility Mod
Version 1.0.4, based on Remnants of the Precursors 1.04

This is the space strategy game Remnants of the Precursors, by Ray Fowler,
with a layer that makes it playable without sight. Everything the game
shows is spoken through your screen reader, and every action can be done
with the keyboard. The game rules are unchanged.

Speech goes through Universal Speech, which talks to JAWS, NVDA and other
screen readers. If no screen reader is running, the Windows voice (SAPI)
is used.


REQUIREMENTS

Windows 10 or 11, 64-bit.
About 2.5 GB of free disk space and 4 GB of memory.
JAWS or NVDA, or no screen reader at all (Windows voice).
Nothing else: Java is included in the jre folder.


INSTALLING

Option 1, install: unpack the zip file, open the unpacked folder and run
install.bat. It copies the game to your user folder
(AppData\Local\Remnants Accessible) and creates a shortcut called
"Remnants of the Precursors Accessible" on the desktop and in the Start
menu. No administrator rights are needed.

Option 2, portable: unpack the zip file anywhere you can write to (not
Program Files) and run "Remnants Accessible.bat" in that folder.

Windows may warn that the files come from the internet. If it does, choose
"More info", then "Run anyway". If speech is missing, open the
Properties of the zip file before unpacking it and tick "Unblock".


STARTING

Run the shortcut, or "Remnants Accessible.bat". After a few seconds you
hear "Remnants of the Precursors, accessibility mod. Press F1 for keyboard
help", then the main menu.

The game window must have the keyboard focus. If you hear nothing when
you press keys, press Alt Tab until you are on the game window.


FIRST STEPS

1. In the main menu press Down to "New Game" and Enter.
2. Choose your race with Left and Right, then go to "Next" and press Enter.
3. Choose the galaxy size, difficulty and opponents, then "Start game"
   and confirm.
4. The introduction is read. Enter continues.
5. On the galaxy map, press F5 for your status, Page Down to go through
   the lists of systems and fleets, Enter on an item for its actions.
6. Press N to end the turn. The turn summary is read when the next turn
   starts.

F1 always lists the commands of the screen you are on. KEYBOARD.txt has
the full list.


SETTINGS

Press Control F1 in the game, or edit accessibility.ini in the game folder
with Notepad. You can change:
- verbosity: low (only essential messages), normal, high (extra details)
- which speech output to prefer: auto, JAWS, NVDA, SAPI5 and others
- whether the Windows voice is used when no screen reader runs
- braille output
- a speech log file for bug reports
- turn summaries, reading coordinates, reading dialogs automatically
- every key binding

The game's own options (sound, music, autosave) are in the game menu
under Settings.


SAVED GAMES

Games are saved in the game folder. The uninstaller copies them to
Documents\Remnants Accessible saves before removing the game.


UNINSTALLING

If you used install.bat, run uninstall.bat in the installed folder
(AppData\Local\Remnants Accessible). It removes the shortcuts and the game
and keeps your saved games as described above. A portable copy is removed
by deleting its folder.


IF SOMETHING GOES WRONG

No speech at all: make sure UniversalSpeech.dll and nvdaControllerClient.dll
are in the game folder next to Remnants.jar, and start the game with
"Remnants Accessible.bat", not by opening Remnants.jar.

Speech uses the Windows voice although NVDA is running: check that
nvdaControllerClient.dll is in the game folder, and that NVDA was started
before the game.

To report a problem, start "Remnants Accessible with log.bat", repeat what
went wrong, close the game, and send accessibility-run.log. For a record of
what was spoken, set speech_log=true in accessibility.ini; the speech is
then written to accessibility-speech.log.


CREDITS AND LICENSES

Remnants of the Precursors by Ray Fowler. Source code: GNU GPL version 3.
Artwork by Peter Penev, sound and music by Remi Agullo, both under the
Creative Commons Attribution-NonCommercial-NoDerivatives 4.0 license: the
game may be shared, but not sold, and the artwork and sounds must not be
changed. See LICENSE.txt.
Accessibility mod: GNU GPL version 3, see licenses\GPL-3.0.txt. The complete
Java source code of this build is in source\RemnantsAccessible-source.zip.
Universal Speech by Quentin Cosendey, MIT license, see
licenses\UniversalSpeech-MIT.txt.
NVDA Controller Client by NV Access, GNU LGPL version 2.1, see
licenses\LGPL-2.1.txt.
Java runtime: OpenJDK, GNU GPL version 2 with the Classpath Exception, see
the jre\legal folder.
