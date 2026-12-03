/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.game;

import rotp.util.Base;

/** Gives static describer classes access to the game's Base helpers. */
final class G implements Base {
    static final G g = new G();
    private G() { }
}
