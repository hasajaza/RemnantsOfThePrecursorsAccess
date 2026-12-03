/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access;

import java.util.ArrayList;
import java.util.List;
import rotp.ui.access.speech.SpeechManager;

/**
 * F1 help: a browsable list of the commands for the current screen,
 * the global commands with their current keys, the game's own keyboard
 * shortcuts and the speech engine in use.
 */
public final class AccessibilityHelp {
    private AccessibilityHelp() { }

    /** The game's own shortcuts that keep working with the accessibility layer. */
    static final String[] GAME_KEYS = {
        "Galaxy map: N ends the turn",
        "Galaxy map: Control and Shift F1 opens the game's own visual help",
        "Galaxy map: F2 and F3 in the original game are replaced by the accessibility commands; use Page Up and Page Down to change lists instead",
        "Galaxy map: G galaxy map, D ship design, F fleets, S systems, R races and diplomacy, C colonies, T technology",
        "Galaxy map: Escape opens the game menu with save, load and settings",
        "Main menu: C continue, N new game, L load, S save, T settings, E exit",
        "Ship combat: R retreat, A auto combat, D done, N next ship, W wait, S scan, M move, Space toggles the turn",
        "Ship design: Escape returns to the map",
    };

    public static void open(AccessScreen screen) {
        AccessibilityManager mgr = AccessibilityManager.instance();
        AccessMenu existing = mgr.topMenu();
        if (existing != null && existing.name().startsWith("Accessibility help"))
            return;
        final String screenName = screen == null ? "no screen" : screen.name();
        final List<String> screenActions = screen == null ? new ArrayList<>() : screen.actions();
        AccessMenu m = new AccessMenu("Accessibility help for " + screenName + ". Up and Down arrows read the help, Escape closes", () -> {
            List<AccessItem> items = new ArrayList<>();
            if (screenActions.isEmpty())
                items.add(AccessItem.of("This screen has no special commands. Keys go to the game."));
            for (String a : screenActions)
                items.add(AccessItem.of(a));
            for (Command c : Command.values()) {
                if (c.scope == Command.Scope.GLOBAL)
                    items.add(AccessItem.of(() -> mgr.keyName(c) + ": " + c.description));
            }
            items.add(AccessItem.of("Other commands, used where they apply:"));
            for (Command c : Command.values()) {
                if (c.scope == Command.Scope.SCREEN)
                    items.add(AccessItem.of(() -> mgr.keyName(c) + ": " + c.description));
            }
            for (String k : GAME_KEYS)
                items.add(AccessItem.of(k));
            items.add(AccessItem.of(() -> "Speech output: " + SpeechManager.instance().engineDescription()));
            items.add(AccessItem.of("Inside lists, type a letter to jump to the next item starting with it. Escape closes menus."));
            return items;
        });
        mgr.openMenu(m);
    }
}
