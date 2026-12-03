/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.game;

import java.awt.event.KeyEvent;
import rotp.ui.RotPUI;

/**
 * Sends a key press to the game's own key handler, exactly as if the user
 * had pressed it with the accessibility layer turned off. Used to trigger
 * actions that the game only exposes through its keyboard shortcuts.
 */
public final class GameKeys {
    private GameKeys() { }

    public static KeyEvent event(int keyCode, char ch, int modifiers) {
        return new KeyEvent(RotPUI.instance(), KeyEvent.KEY_PRESSED, System.currentTimeMillis(),
                modifiers, keyCode, ch);
    }
    /** Key press routed through RotPUI (glass pane first, then the selected panel). */
    public static void press(int keyCode) {
        press(keyCode, KeyEvent.CHAR_UNDEFINED);
    }
    public static void press(int keyCode, char ch) {
        RotPUI.instance().keyPressed(event(keyCode, ch, 0));
        RotPUI.instance().keyReleased(new KeyEvent(RotPUI.instance(), KeyEvent.KEY_RELEASED,
                System.currentTimeMillis(), 0, keyCode, ch));
    }
}
