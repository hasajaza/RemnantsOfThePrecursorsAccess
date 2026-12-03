/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access;

import java.util.ArrayList;
import java.util.List;
import rotp.ui.access.speech.SpeechManager;

/** Control F1: accessibility settings and key bindings, saved to accessibility.ini. */
public final class AccessibilitySettingsMenu {
    private AccessibilitySettingsMenu() { }
    static final String[] ENGINES = { "auto", "Jaws", "NVDA", "SAPI5" };

    static String onOff(boolean b) { return b ? "on" : "off"; }
    static void say(String s) { SpeechManager.instance().say(s); }

    public static void open() {
        AccessibilityManager mgr = AccessibilityManager.instance();
        AccessibilitySettings s = mgr.settings();
        SpeechManager sm = SpeechManager.instance();
        AccessMenu m = new AccessMenu("Accessibility settings", () -> {
            List<AccessItem> items = new ArrayList<>();
            items.add(AccessItem.of(() -> "Verbosity: " + AccessibilitySettings.verbosityName(s.verbosity))
                .onAdjust(d -> { s.verbosity = Math.max(0, Math.min(2, s.verbosity + d)); sm.verbosity(s.verbosity); s.save(); })
                .detail(() -> "Low speaks only essential information. Normal adds positions and confirmations. High adds details for every item."));
            items.add(bool("Turn summary after each turn", () -> s.turnSummary, b -> s.turnSummary = b));
            items.add(bool("Read coordinates on the galaxy map", () -> s.readCoordinates, b -> s.readCoordinates = b));
            items.add(bool("Read dialogs automatically", () -> s.autoReadDialogs, b -> s.autoReadDialogs = b));
            items.add(bool("Braille output", () -> s.braille, b -> { s.braille = b; sm.braille(b); }));
            items.add(bool("Speech log file", () -> s.speechLog, b -> s.speechLog = b)
                .detail(() -> "Writes every announcement to accessibility-speech.log next to the game. Takes effect after restarting the game."));
            items.add(AccessItem.of(() -> "Preferred speech engine: " + s.preferredEngine)
                .onAdjust(d -> {
                    int i = 0;
                    for (int k=0;k<ENGINES.length;k++)
                        if (ENGINES[k].equalsIgnoreCase(s.preferredEngine))
                            i = k;
                    s.preferredEngine = ENGINES[((i + d) % ENGINES.length + ENGINES.length) % ENGINES.length];
                    s.save();
                })
                .detail(() -> "Auto uses the running screen reader. Takes effect after restarting the game. Current output: " + sm.engineDescription()));
            items.add(AccessItem.of("Key bindings").onActivate(AccessibilitySettingsMenu::openKeys));
            items.add(AccessItem.of(() -> "Settings file: " + (s.file() == null ? "not available" : s.file().getAbsolutePath())));
            return items;
        });
        mgr.openMenu(m);
    }
    static AccessItem bool(String label, java.util.function.BooleanSupplier get, java.util.function.Consumer<Boolean> set) {
        AccessibilitySettings s = AccessibilityManager.instance().settings();
        Runnable flip = () -> { set.accept(!get.getAsBoolean()); s.save(); };
        return AccessItem.of(() -> label + ": " + onOff(get.getAsBoolean()))
            .onToggle(flip)
            .onAdjust(d -> flip.run());
    }
    static void openKeys() {
        AccessibilityManager mgr = AccessibilityManager.instance();
        AccessibilitySettings s = mgr.settings();
        AccessMenu m = new AccessMenu("Key bindings. Enter changes a key, Delete is not used; Escape closes", () -> {
            List<AccessItem> items = new ArrayList<>();
            for (Command c : Command.values()) {
                items.add(AccessItem.of(() -> c.description + ": " + mgr.keyName(c))
                    .onActivate(() -> mgr.captureKey(kb -> {
                        Command clash = null;
                        for (Command o : Command.values())
                            if (o != c && kb.equals(s.key(o)) && o.scope == Command.Scope.GLOBAL)
                                clash = o;
                        if (clash != null) {
                            say(kb.spoken() + " is already used for " + clash.description + ". Not changed.");
                            return;
                        }
                        s.key(c, kb);
                        mgr.rebuildKeyMap();
                        s.save();
                        say(c.description + " is now " + kb.spoken() + ".");
                    })));
            }
            items.add(AccessItem.of("Restore all default keys").onActivate(() -> {
                s.resetKeys();
                mgr.rebuildKeyMap();
                s.save();
                say("Default keys restored.");
            }));
            return items;
        });
        mgr.openMenu(m);
    }
}
