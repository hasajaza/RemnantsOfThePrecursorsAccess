/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.screens;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import rotp.ui.access.AccessItem;
import rotp.ui.access.AccessList;
import rotp.ui.access.AccessScreen;
import rotp.ui.access.Fmt;
import rotp.ui.access.game.GameKeys;
import rotp.ui.game.HelpUI;

/**
 * The game's own help overlay (shown on the first turn and with the
 * game's help key). Its text boxes are read as a list; Enter shows the
 * next help page, Escape closes the help, as in the game.
 */
public class HelpScreen extends AccessScreen {
    private final HelpUI ui;
    public HelpScreen(HelpUI ui) {
        this.ui = ui;
        list = new AccessList("", this::items);
    }
    @Override
    public String name() { return "Game help"; }
    @Override
    public String summary() {
        return Fmt.sentences(texts()) + " Press Enter for the next help page, or Escape to close the help.";
    }
    private List<String> texts() {
        List<String> out = new ArrayList<>();
        for (String t : ui.accessTexts())
            out.add(Fmt.clean(t));
        return out;
    }
    private List<AccessItem> items() {
        List<AccessItem> items = new ArrayList<>();
        for (String t : texts())
            items.add(AccessItem.of(t));
        items.add(AccessItem.of("Next help page").onActivate(() -> GameKeys.press(KeyEvent.VK_ENTER)));
        items.add(AccessItem.of("Close help").onActivate(() -> GameKeys.press(KeyEvent.VK_ESCAPE)));
        return items;
    }
    @Override
    public Object stateKey() { return ui.accessTexts().hashCode(); }
    @Override
    public void onStateChanged() {
        list.refresh();
        list.index(0);
        announce();
    }
}
