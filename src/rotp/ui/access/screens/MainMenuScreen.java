/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.screens;

import java.util.ArrayList;
import java.util.List;
import rotp.ui.RotPUI;
import rotp.ui.access.AccessItem;
import rotp.ui.access.AccessList;
import rotp.ui.access.AccessScreen;
import rotp.ui.game.GameUI;
import rotp.util.LanguageManager;

/** Title screen menu. Every item calls the same GameUI method as the painted menu. */
public class MainMenuScreen extends AccessScreen {
    private final GameUI ui;

    public MainMenuScreen(GameUI ui) {
        this.ui = ui;
        list = new AccessList("Main menu", this::items);
    }
    @Override
    public String name() { return "Main menu"; }

    private List<AccessItem> items() {
        List<AccessItem> items = new ArrayList<>();
        if (ui.accessCanRestart()) {
            items.add(AccessItem.of(text("GAME_MENU_RESTART")).onActivate(ui::restartGame)
                .detail(() -> "The display mode was changed. The game must restart to apply it."));
            items.add(AccessItem.of(text("GAME_MENU_SETTINGS")).onActivate(ui::goToSettings));
            return items;
        }
        items.add(AccessItem.of(text("GAME_MENU_CONTINUE")).enabledWhen(ui::accessCanContinue)
            .onActivate(ui::continueGame).detail(() -> "Return to the game in progress, or load the most recent autosave."));
        items.add(AccessItem.of(text("GAME_MENU_NEW_GAME")).onActivate(ui::newGame));
        items.add(AccessItem.of(text("GAME_MENU_LOAD_GAME")).onActivate(ui::loadGame));
        items.add(AccessItem.of(text("GAME_MENU_SAVE_GAME")).enabledWhen(ui::accessCanSave).onActivate(ui::saveGame));
        items.add(AccessItem.of(text("GAME_MENU_SETTINGS")).onActivate(ui::goToSettings));
        if (ui.accessCanManual())
            items.add(AccessItem.of(text("GAME_MENU_OPEN_MANUAL")).onActivate(ui::accessOpenManual)
                .detail(() -> "Opens the game manual, a PDF file, in your default PDF reader."));
        items.add(AccessItem.of(() -> "Language: " + LanguageManager.current().currentLanguage())
            .onAdjust(d -> {
                int n = LanguageManager.current().languageNames().size();
                if (n == 0)
                    return;
                int i = ((LanguageManager.selectedLanguage() + d) % n + n) % n;
                ui.accessSelectLanguage(i);
            })
            .detail(() -> "Left and Right arrows change the game language. Accessibility messages stay in English; game names and labels follow the selected language."));
        items.add(AccessItem.of(text("GAME_MENU_EXIT")).onActivate(ui::exitGame));
        return items;
    }
    @Override
    public void onShow() {
        super.onShow();
        if (ui.accessCanContinue() && list.size() > 0)
            list.index(0);
        else
            list.index(1);
    }
    @Override
    public Object stateKey() { return ui.accessCanRestart() + "/" + ui.accessCanSave(); }
    @Override
    public void onStateChanged() { list.refresh(); }
    static RotPUI rotp() { return RotPUI.instance(); }
}
