/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access;

import java.awt.event.KeyEvent;
import java.util.List;
import java.util.function.Supplier;

/**
 * A modal accessible menu opened on top of a game screen (help, settings,
 * action menus for a star system or fleet, destination pickers...). While
 * a menu is open it receives all keys except the global commands, so the
 * game underneath never sees them. Escape closes it.
 */
public class AccessMenu extends AccessScreen {
    private final String name;
    private Runnable onClose;
    private boolean closeOnActivate = false;

    public AccessMenu(String name, Supplier<List<AccessItem>> items) {
        this.name = name;
        list = new AccessList(name, items);
    }
    public AccessMenu onClose(Runnable r)          { onClose = r; return this; }
    /** Close automatically after an item is activated. */
    public AccessMenu closeOnActivate(boolean b)   { closeOnActivate = b; return this; }
    public AccessList list()                        { return list; }

    @Override
    public String name()     { return name; }
    @Override
    public String summary()  { return list.isEmpty() ? "Empty list." : list.currentSpoken(); }
    @Override
    public List<String> actions() {
        List<String> a = super.actions();
        a.add("Space: toggle the current item where possible");
        a.add("Letters: jump to the next item starting with that letter");
        a.add("Escape: close this menu");
        return a;
    }
    @Override
    public boolean handleCommand(Command c, KeyEvent e) {
        if (c == Command.NAV_BACK) {
            manager().closeMenu(this);
            return true;
        }
        if (c == Command.NAV_ACTIVATE && closeOnActivate) {
            AccessItem it = list.current();
            if (it != null && it.enabled() && it.canActivate()) {
                manager().closeMenu(this, false);
                it.activate();
                return true;
            }
        }
        return super.handleCommand(c, e);
    }
    /** Keys that are not commands: letters jump through the list. */
    public boolean handleTyped(char ch) {
        return list.jumpToLetter(ch);
    }
    void closed() {
        if (onClose != null)
            onClose.run();
    }
}
