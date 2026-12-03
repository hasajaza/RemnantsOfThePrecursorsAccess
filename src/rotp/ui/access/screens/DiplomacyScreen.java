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
import rotp.ui.access.Command;
import rotp.ui.access.Fmt;
import rotp.ui.access.game.GameKeys;
import rotp.ui.diplomacy.DiplomaticMessage;
import rotp.ui.tech.DiplomaticMessageUI;

/**
 * Diplomatic messages: proposals, threats and replies from other empires,
 * and the menus the player uses to talk to them. Each reply is chosen
 * with the same number key the game uses (1 to 6).
 */
public class DiplomacyScreen extends AccessScreen {
    private final DiplomaticMessageUI ui;
    public DiplomacyScreen(DiplomaticMessageUI ui) {
        this.ui = ui;
        list = new AccessList("", this::items);
    }
    @Override
    public String name() {
        Empire e = ui.accessEmpire();
        if (e == null)
            return "Diplomacy";
        return e.isPlayer() ? "Diplomacy, your diplomat" : "Diplomacy, " + e.name() + ", " + e.raceName();
    }
    String message() {
        DiplomaticMessage m = ui.accessMessage();
        List<String> parts = new ArrayList<>();
        parts.add(Fmt.clean(ui.accessRemark()));
        parts.add(Fmt.clean(ui.accessRemarkDetail()));
        if (m != null)
            for (int i=0;i<m.numDataLines();i++)
                parts.add(Fmt.clean(m.dataLine(i)));
        return Fmt.sentences(parts);
    }
    @Override
    public String summary() {
        return message() + " Choices: " + list.currentSpoken();
    }
    private List<AccessItem> items() {
        List<AccessItem> items = new ArrayList<>();
        DiplomaticMessage m = ui.accessMessage();
        if (m == null)
            return items;
        int n = Math.min(m.numReplies(), DiplomaticMessage.MAX_SELECTIONS);
        for (int i=0;i<n;i++) {
            final int opt = i;
            items.add(AccessItem.of(() -> {
                    String d = Fmt.clean(m.replyDetail(opt));
                    return (opt+1) + ": " + Fmt.clean(m.reply(opt)) + (d.isEmpty() ? "" : ", " + d);
                })
                .enabledWhen(() -> m.enabled(opt))
                .onActivate(() -> choose(opt)));
        }
        items.add(AccessItem.of(() -> "Message: " + message()));
        return items;
    }
    private void choose(int opt) {
        if (ui.accessWaiting()) {
            speak("The diplomat is still speaking. Try again in a moment.");
            return;
        }
        GameKeys.press(KeyEvent.VK_1 + opt);
    }
    @Override
    public boolean handleCommand(Command c, KeyEvent e) {
        if (c == Command.NAV_BACK) {
            if (ui.accessWaiting()) {
                speak("Please wait a moment.");
                return true;
            }
            return false; // the game's Escape handling closes or cancels the message
        }
        return super.handleCommand(c, e);
    }
    @Override
    public Object stateKey() {
        DiplomaticMessage m = ui.accessMessage();
        return m == null ? null : System.identityHashCode(m) + "/" + ui.accessRemark();
    }
    @Override
    public void onStateChanged() {
        list.refresh();
        list.index(0);
        announce();
    }
    @Override
    public List<String> actions() {
        List<String> a = super.actions();
        a.add("Number keys 1 to 6 also choose a reply directly");
        a.add("Escape: close the message where the game allows it");
        return a;
    }
}
