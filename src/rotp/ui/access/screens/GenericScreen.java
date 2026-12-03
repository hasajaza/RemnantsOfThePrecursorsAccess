/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.screens;

import java.util.ArrayList;
import java.util.List;
import rotp.ui.access.AccessScreen;

/**
 * Screen with no list of its own: announces its name and a short
 * explanation, and passes every key to the game's own keyboard handling.
 */
public class GenericScreen extends AccessScreen {
    private final String name;
    private final String hint;
    public GenericScreen(String name, String hint) {
        this.name = name;
        this.hint = hint;
    }
    @Override
    public String name()    { return name; }
    @Override
    public String summary() { return hint; }
    @Override
    public List<String> actions() {
        List<String> a = new ArrayList<>();
        a.add(hint);
        return a;
    }
}
