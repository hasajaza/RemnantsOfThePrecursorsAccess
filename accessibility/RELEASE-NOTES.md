Remnants of the Precursors 1.04 with a screen reader accessibility layer, for Windows 10 and 11 (64-bit).

Download `RemnantsAccessible-1.0.6-win64.zip`, unpack it, and run `install.bat`, or run `Remnants Accessible.bat` from the unpacked folder. Java, Universal Speech and the NVDA controller client are included. Read `README.txt` and `KEYBOARD.txt` in the package.

Version 1.0.6: Shift F1 opens the game's own help pages for the current screen. F8 reads more of the game's own descriptions: planet resources, ruins and environments with their effects, trade, diplomacy and spying, costs, and the locked research tier. The transport menu says that it also moves population between your colonies.

Version 1.0.5: a colony in rebellion says what that means, as the game's news does. Your empire menu (R, Enter on your empire) lists colonies in rebellion and reads internal security as the races screen shows it. Only information the game screens show is read; no game rules were changed.

Version 1.0.4: fixes NVDA not being used (speech went to the Windows voice). The included UniversalSpeech.dll could not find nvdaControllerClient.dll because of a path mistake in the 64-bit build; it is rebuilt with that line fixed. TEST-REPORT.txt section 8 shows the new NVDA loading test, which uses a stand-in for NVDA's controller client, not NVDA itself.

Version 1.0.3: finance report (Control Shift T), a Treasury menu with the reserve tax, sending treasury funds to a colony, alien fleets in the fleet summary, the Races screen's diplomacy, intelligence and military information, and a fix for colonies that said they were building a ship with 0 percent ship spending. See CHANGELOG.txt.

Version 1.0.2: unexplored systems, which have no name until visited, are read as "unnamed system at" their coordinates in the map lists, fleet destinations and fleet locations, and fleet destinations also give the direction from the fleet.

Version 1.0.1 fixes the game not starting on computers where the Java Access Bridge is turned on (JAWS turns it on when it is installed). Java stopped with "Assistive Technology not found: com.sun.java.accessibility.AccessBridge" before the window opened. The included Java runtime now has the Java accessibility module, and the Windows test runs with the Access Bridge turned on.

- Speech through JAWS, NVDA and other screen readers via Universal Speech, with the Windows voice when no screen reader runs.
- Every screen can be used from the keyboard: menus, new game setup, galaxy map, colonies, research, fleets, ship design, races and diplomacy, turn events, and space combat as a text grid.
- F1 help, F2 screen, F3 repeat, F4 stop, F5 status, F6 actions, F7 selection, F8 details. All keys can be changed.
- The game rules are unchanged.

Testing: the package in this release was built by GitHub Actions. A copy was tested on Windows Server with its own Java runtime and speech libraries; the results are in `TEST-REPORT.txt` inside the zip. The automated build machines cannot run JAWS or NVDA. The player who asked for this mod has played version 1.0.5 with JAWS and with NVDA on Windows and reports that speech and the keys work with both.

Licenses: the game code is GPL 3. The art and sound are CC BY-NC-ND 4.0, which allows sharing but not selling and not changing them. Universal Speech is MIT and the NVDA controller client is LGPL 2.1. The complete source code is inside the package.
