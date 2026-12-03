# Remnants of the Precursors Accessibility Mod: developer notes

This folder holds everything around the accessibility layer except its Java code. The code is in
`src/rotp/ui/access`, inside the game's source tree, because it calls the game's classes directly.
The player documentation is in `windows/README.txt` and `windows/KEYBOARD.txt`.

## Layout

| Path | Contents |
|---|---|
| `src/rotp/ui/access/` | Core: `AccessibilityManager` (key dispatcher, screen tracking), `AccessScreen`, `AccessList`, `AccessMenu`, `AccessItem`, `Command`, `KeyBinding`, `AccessibilitySettings`, help and settings menus |
| `src/rotp/ui/access/speech/` | `SpeechManager` (queue thread, deduplication, verbosity, history), `UniversalSpeechAdapter`, `SapiFallbackEngine` |
| `src/rotp/ui/access/screens/` | Screens for menus, setup, load/save, help, technology, diplomacy, council, combat and turn events |
| `src/rotp/ui/access/game/` | Galaxy map, describers (systems, planets, fleets, ships, research, status, turn summary), fleet and transport orders, management screens, mapping from game panels to screens (`GameScreens`, `ExtraScreens`, `ManagementScreens`) |
| `src/quentinc/UniversalSpeech.java` | Official Universal Speech Java binding, unchanged |
| `tests/` | `UnitTests` (no game, no display), `IntegrationTest` + `GameDriver` (plays the real game with java.awt.Robot), `WriteDefaultSettings` (build helper) |
| `native/` | 64-bit `UniversalSpeech.dll` and `nvdaControllerClient.dll`, where they come from, and the script that rebuilds the DLL |
| `windows/` | Files copied into the Windows package: launchers, install and uninstall scripts, README, KEYBOARD, CHANGELOG |
| `licenses/` | License texts for the bundled components |
| `build.sh` | Compiles the game and the mod (Java 8 bytecode), writes `out/Remnants.jar`, compiles and runs the unit tests |
| `make-windows-dist.sh` | Puts together `out/RemnantsAccessible-<version>-win64` with a Java runtime and zips it |

## How the layer works

`Rotp.main` calls `AccessibilityManager.startGame()` once the window is visible. The manager:

1. Loads `accessibility.ini` from the game folder.
2. Starts `SpeechManager`, which tries Universal Speech, then PowerShell SAPI, and otherwise stays silent.
3. Adds a `KeyEventDispatcher`. It handles the global commands (F1 to F8 and the Control combinations)
   and sends screen commands to the active `AccessScreen`. A key the screen does not use goes on to the
   game unchanged.
4. Every 150 ms it resolves which game panel or glass pane is showing (`GameScreens`). When the screen
   or its `stateKey()` changes, it announces the screen.

Screens read the game's model objects. They act through the same methods the game's mouse handlers call,
or by sending the game's own key events (`GameKeys`). Data about other empires comes only from what the
player knows (`player().sv`, empire views, spy reports).

Game files changed: small accessor methods, each marked with the comment "Accessibility mod". Also
`Rotp.java` (startup hook, and relaunching with the running Java runtime) and `GameSession.java`
(turn start and end hooks). No rules were changed.

## Building

```bash
accessibility/build.sh
```

```bash
JDK4PY_WHEEL=/path/to/jdk4py-21.0.8.2-py3-none-win_amd64.whl TEST_REPORT=report.txt accessibility/make-windows-dist.sh
```

Instead of the wheel, `JRE_DIR` can name any 64-bit Windows Java 11+ runtime that has `java.desktop` and
`jdk.management`, for example one made with `jlink` (see the workflow).

## Tests

```bash
java -cp accessibility/out/test-classes:accessibility/out/classes rotp.ui.access.UnitTests
```

```bash
cd accessibility/out && xvfb-run -a -s "-screen 0 1280x1024x24" java -Drotp.access.debug=true -Xmx2g -cp test-classes:Remnants.jar rotp.ui.access.IntegrationTest 20 report.txt
```

The integration test starts a new game with the keyboard only. It checks the speech for the menus, the
galaxy map, the management screens and the design editor, then plays the given number of turns, answering
each screen with keys. It fails on any error the accessibility layer catches internally
(`-Drotp.access.debug=true` also prints them).

`.github/workflows/accessibility.yml` runs the build, the unit tests, the DLL rebuild and the integration
test on Linux. It also builds the package on Windows and runs the unit tests and the integration test
there with the real `UniversalSpeech.dll`.
