/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.game;

import rotp.ui.BasePanel;
import rotp.ui.access.AccessScreen;

/** Screens for the remaining game panels (turn events, diplomacy, combat, management screens). */
final class ExtraScreens {
    private ExtraScreens() { }

    static String panelName(BasePanel p) {
        String n = p.getClass().getSimpleName();
        if (n.endsWith("UI"))
            n = n.substring(0, n.length()-2);
        return n.replaceAll("([a-z])([A-Z])", "$1 $2");
    }
    static AccessScreen glass(GameScreens gs, BasePanel p) {
        return null;
    }
    static AccessScreen panel(GameScreens gs, BasePanel p) {
        return null;
    }
}
