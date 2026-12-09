/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access;

/**
 * Every keyboard command offered by the accessibility layer, with its
 * default key. Users can rebind any command in accessibility.ini
 * (key.COMMAND_NAME=Ctrl+Shift+X) or from the in-game accessibility
 * settings menu (Ctrl+F1).
 *
 * Keys that are not bound to a command, or whose command is not used by
 * the current screen, are passed unchanged to the original game.
 */
public enum Command {
    // ---- global commands, available on every screen ----
    HELP          ("F1",          Scope.GLOBAL, "Accessibility help: list of all keyboard commands"),
    READ_SCREEN   ("F2",          Scope.GLOBAL, "Read the current screen"),
    REPEAT        ("F3",          Scope.GLOBAL, "Repeat the last announcement"),
    STOP_SPEECH   ("F4",          Scope.GLOBAL, "Stop speech immediately"),
    STATUS        ("F5",          Scope.GLOBAL, "Read game status: year, treasury, research, colonies, wars"),
    ACTIONS       ("F6",          Scope.GLOBAL, "Read the actions available on this screen"),
    SELECTION     ("F7",          Scope.GLOBAL, "Read the current selection"),
    CONTEXT       ("F8",          Scope.GLOBAL, "Read detailed information about the current selection"),
    GAME_HELP     ("Shift+F1",    Scope.GLOBAL, "Open the game's own help pages for this screen"),
    SETTINGS      ("Ctrl+F1",     Scope.GLOBAL, "Accessibility settings and key bindings"),
    HISTORY       ("Ctrl+F2",     Scope.GLOBAL, "Speech history: review recent announcements"),
    VERBOSITY     ("Ctrl+F3",     Scope.GLOBAL, "Change verbosity: low, normal, high"),
    MUTE          ("Ctrl+F4",     Scope.GLOBAL, "Turn accessibility speech off or on"),
    TURN_SUMMARY  ("Ctrl+F5",     Scope.GLOBAL, "Read the last turn summary and alerts again"),

    // ---- list navigation, used by menus, lists and dialogs ----
    NAV_PREV      ("Up",          Scope.SCREEN, "Previous item"),
    NAV_NEXT      ("Down",        Scope.SCREEN, "Next item"),
    NAV_FIRST     ("Home",        Scope.SCREEN, "First item"),
    NAV_LAST      ("End",         Scope.SCREEN, "Last item"),
    NAV_DECREASE  ("Left",        Scope.SCREEN, "Decrease value or previous option"),
    NAV_INCREASE  ("Right",       Scope.SCREEN, "Increase value or next option"),
    NAV_ACTIVATE  ("Enter",       Scope.SCREEN, "Activate the current item or open its action menu"),
    NAV_TOGGLE    ("Space",       Scope.SCREEN, "Toggle the current item (for example a spending lock)"),
    NAV_BACK      ("Escape",      Scope.SCREEN, "Close the accessibility menu or go back"),
    NAV_PREV_GROUP("Page_Up",     Scope.SCREEN, "Previous list, filter or tab"),
    NAV_NEXT_GROUP("Page_Down",   Scope.SCREEN, "Next list, filter or tab"),

    // ---- galaxy map ----
    MAP_SEARCH    ("Ctrl+Shift+F", Scope.SCREEN, "Galaxy map: search for a star system by name"),
    MAP_GRID_UP   ("Ctrl+Up",     Scope.SCREEN, "Galaxy map: move the grid cursor north"),
    MAP_GRID_DOWN ("Ctrl+Down",   Scope.SCREEN, "Galaxy map: move the grid cursor south"),
    MAP_GRID_LEFT ("Ctrl+Left",   Scope.SCREEN, "Galaxy map: move the grid cursor west"),
    MAP_GRID_RIGHT("Ctrl+Right",  Scope.SCREEN, "Galaxy map: move the grid cursor east"),
    MAP_COLONY_SUMMARY("Ctrl+Shift+C", Scope.SCREEN, "Galaxy map: summary of all your colonies"),
    MAP_RESEARCH_SUMMARY("Ctrl+Shift+R", Scope.SCREEN, "Research summary"),
    MAP_FLEET_SUMMARY("Ctrl+Shift+L", Scope.SCREEN, "Galaxy map: summary of your fleets"),
    MAP_EMPIRES_SUMMARY("Ctrl+Shift+E", Scope.SCREEN, "Summary of known empires and diplomatic relations"),
    MAP_FINANCE_SUMMARY("Ctrl+Shift+T", Scope.SCREEN, "Galaxy map: finance report: treasury, reserve tax, income and costs"),

    // ---- space combat ----
    COMBAT_NEXT_STACK   ("Tab",       Scope.SCREEN, "Combat: move the cursor to the next ship stack"),
    COMBAT_PREV_STACK   ("Shift+Tab", Scope.SCREEN, "Combat: move the cursor to the previous ship stack"),
    COMBAT_CURSOR_HOME  ("Ctrl+Home", Scope.SCREEN, "Combat: move the cursor to the ship whose turn it is"),
    COMBAT_LIST         ("Ctrl+Shift+B", Scope.SCREEN, "Combat: list all forces and their grid positions");

    public enum Scope { GLOBAL, SCREEN }

    public final String defaultKey;
    public final Scope scope;
    public final String description;
    Command(String key, Scope sc, String desc) {
        defaultKey = key;
        scope = sc;
        description = desc;
    }
}
