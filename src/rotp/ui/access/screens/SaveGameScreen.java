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
import rotp.ui.access.Command;
import rotp.ui.access.game.FleetActions;
import rotp.ui.game.SaveGameUI;

/** Save game: type a new file name or overwrite an existing save. */
public class SaveGameScreen extends AccessScreen {
    private final SaveGameUI ui;

    public SaveGameScreen(SaveGameUI ui) {
        this.ui = ui;
        list = new AccessList("", this::items);
    }
    @Override
    public String name() { return "Save game"; }
    @Override
    public String summary() {
        return ui.accessSaving() ? "Saving, please wait." : list.currentSpoken();
    }
    private List<AccessItem> items() {
        List<AccessItem> items = new ArrayList<>();
        items.add(AccessItem.of(() -> "Save as new file, name: " + ui.accessNewFileName())
            .onActivate(() -> manager().startTextInput("Save file name", ui.accessNewFileName(), s -> {
                if (s.isEmpty()) {
                    speak("No name typed. Nothing saved.");
                    return;
                }
                speak("Saving " + s + ".");
                ui.accessSave(0, s);
            }, null))
            .detail(() -> "Press Enter, type a name and press Enter again to save."));
        int n = ui.accessFileCount();
        for (int i=1;i<n;i++) {
            final int idx = i;
            items.add(AccessItem.of(() -> "Overwrite " + ui.accessFileName(idx) + ", " + ui.accessFileDate(idx))
                .onActivate(() -> FleetActions.confirm("Overwrite the saved game " + ui.accessFileName(idx) + "?", () -> {
                    speak("Saving " + ui.accessFileName(idx) + ".");
                    ui.accessSave(idx, ui.accessFileName(idx));
                })));
        }
        items.add(AccessItem.of("Cancel").onActivate(ui::cancelSave));
        return items;
    }
    @Override
    public void onShow() { super.onShow(); list.index(0); }
    @Override
    public Object stateKey() { return ui.accessSaving() + "/" + ui.accessFileCount(); }
    @Override
    public void onStateChanged() { list.refresh(); }
    @Override
    public boolean handleCommand(Command c, KeyEvent e) {
        if (c == Command.NAV_BACK) {
            ui.cancelSave();
            return true;
        }
        return super.handleCommand(c, e);
    }
}
