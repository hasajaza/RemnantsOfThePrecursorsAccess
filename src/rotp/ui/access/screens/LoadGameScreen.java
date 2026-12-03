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
import rotp.ui.game.LoadGameUI;

/** Load game: list of save files, newest first by default. */
public class LoadGameScreen extends AccessScreen {
    private final LoadGameUI ui;

    public LoadGameScreen(LoadGameUI ui) {
        this.ui = ui;
        list = new AccessList("", this::items);
        list.announcePosition(true);
    }
    @Override
    public String name() { return ui.accessShowingBackups() ? "Load game, backup saves" : "Load game"; }
    @Override
    public String summary() {
        if (ui.accessLoading())
            return "Loading, please wait.";
        return Bases.BASE.str(ui.accessFileCount()) + " saved games. " + list.currentSpoken();
    }
    static String size(long bytes) {
        return bytes >= 1024*1024 ? String.format("%.1f megabytes", bytes / (1024.0*1024.0)) : (bytes / 1024) + " kilobytes";
    }
    private List<AccessItem> items() {
        List<AccessItem> items = new ArrayList<>();
        int n = ui.accessFileCount();
        for (int i=0;i<n;i++) {
            final int idx = i;
            items.add(AccessItem.of(() -> ui.accessFileName(idx) + ", " + ui.accessFileDate(idx))
                .detail(() -> ui.accessFileName(idx) + ", saved " + ui.accessFileDate(idx) + ", " + size(ui.accessFileSize(idx)) + ". Press Enter to load.")
                .onActivate(() -> { speak("Loading " + ui.accessFileName(idx) + ". Please wait."); ui.accessLoad(idx); }));
        }
        if (ui.accessHasBackups())
            items.add(AccessItem.of(() -> ui.accessShowingBackups() ? "Show normal saves" : "Show backup saves")
                .onActivate(() -> { ui.accessToggleBackups(); list.refresh(); list.index(0); announce(); }));
        items.add(AccessItem.of("Sort by name").onActivate(() -> { ui.accessSortByName(); list.refresh(); speak("Sorted by name. " + list.currentSpoken()); }));
        items.add(AccessItem.of("Sort by date").onActivate(() -> { ui.accessSortByDate(); list.refresh(); speak("Sorted by date. " + list.currentSpoken()); }));
        items.add(AccessItem.of("Sort by size").onActivate(() -> { ui.accessSortBySize(); list.refresh(); speak("Sorted by size. " + list.currentSpoken()); }));
        items.add(AccessItem.of("Cancel, back to main menu").onActivate(ui::cancelLoad));
        return items;
    }
    @Override
    public void onShow() {
        super.onShow();
        list.index(0);
    }
    @Override
    public Object stateKey() { return ui.accessLoading() + "/" + ui.accessFileCount(); }
    @Override
    public void onStateChanged() {
        list.refresh();
        if (ui.accessLoading())
            speak("Loading, please wait.");
    }
    @Override
    public boolean handleCommand(Command c, KeyEvent e) {
        if (c == Command.NAV_BACK) {
            ui.cancelLoad();
            return true;
        }
        return super.handleCommand(c, e);
    }
}
