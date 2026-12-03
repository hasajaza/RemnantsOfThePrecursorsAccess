/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.screens;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import rotp.model.empires.Empire;
import rotp.ui.access.AccessItem;
import rotp.ui.access.AccessList;
import rotp.ui.access.AccessScreen;
import rotp.ui.access.Fmt;
import rotp.ui.access.game.GameKeys;
import static rotp.ui.access.screens.Bases.BASE;

/** The story introduction shown when a new game starts. */
public class RaceIntroScreen extends AccessScreen {
    public RaceIntroScreen() {
        list = new AccessList("", this::items);
    }
    @Override
    public String name() { return "Introduction"; }
    @Override
    public String summary() {
        Empire pl = BASE.player();
        return Fmt.sentences(paragraphs()) + " Your home system is " + pl.sv.name(pl.homeSysId())
                + ". Press Enter on Begin to start playing, or use the arrows to read paragraph by paragraph.";
    }
    static List<String> paragraphs() {
        Empire pl = BASE.player();
        List<String> out = new ArrayList<>();
        for (String p : pl.race().introduction())
            out.add(p.replace("[race]", pl.raceName()));
        return out;
    }
    private List<AccessItem> items() {
        List<AccessItem> items = new ArrayList<>();
        for (String p : paragraphs())
            items.add(AccessItem.of(p));
        items.add(AccessItem.of(() -> BASE.text("INTRO_BEGIN")).onActivate(() -> GameKeys.press(KeyEvent.VK_ENTER)));
        return items;
    }
}
