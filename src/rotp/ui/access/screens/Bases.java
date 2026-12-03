/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.screens;

import rotp.util.Base;

/** Shared access to the game's Base helper methods (text, options, player...). */
final class Bases implements Base {
    static final Bases BASE = new Bases();
    private Bases() { }
}
