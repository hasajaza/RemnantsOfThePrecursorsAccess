/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.screens;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import rotp.ui.UserPreferences;
import rotp.ui.access.AccessItem;
import rotp.ui.access.AccessList;
import rotp.ui.access.AccessScreen;
import rotp.ui.access.Command;
import rotp.ui.game.GameSettingsUI;
import static rotp.ui.access.screens.Bases.BASE;

/** Game settings dialog (display, sound, autosave...). Each item calls the dialog's own toggle method. */
public class GameSettingsScreen extends AccessScreen {
    private final GameSettingsUI ui;

    public GameSettingsScreen(GameSettingsUI ui) {
        this.ui = ui;
        list = new AccessList("", this::items);
    }
    @Override
    public String name() { return "Game settings"; }
    @Override
    public String summary() { return "Enter or arrows change a setting, Escape closes. " + list.currentSpoken(); }

    private static String t(String k) { return BASE.text(k); }
    private AccessItem item(java.util.function.Supplier<String> label, Runnable toggle, String descKey) {
        return AccessItem.of(() -> label.get().trim())
            .onAdjust(d -> { toggle.run(); ui.repaint(); })
            .detail(() -> t(descKey));
    }
    private List<AccessItem> items() {
        List<AccessItem> items = new ArrayList<>();
        items.add(item(ui::displayModeStr, ui::toggleDisplayMode, "GAME_SETTINGS_DISPLAY_MODE_DESC"));
        items.add(item(ui::graphicsStr, () -> ui.toggleGraphics(null), "GAME_SETTINGS_GRAPHICS_DESC"));
        items.add(item(ui::texturesStr, ui::toggleTextures, "GAME_SETTINGS_TEXTURES_DESC"));
        items.add(item(ui::mouseStr, ui::toggleSensitivity, "GAME_SETTINGS_SENSITIVITY_DESC"));
        items.add(item(ui::soundsStr, ui::toggleSounds, "GAME_SETTINGS_SOUNDS_DESC"));
        items.add(AccessItem.of(() -> "Sound volume: " + rotp.util.sound.SoundManager.soundLevel())
            .onAdjust(d -> ui.scrollSounds(d > 0)));
        items.add(item(ui::musicStr, ui::toggleMusic, "GAME_SETTINGS_MUSIC_DESC"));
        items.add(AccessItem.of(() -> "Music volume: " + rotp.util.sound.SoundManager.musicLevel())
            .onAdjust(d -> ui.scrollMusic(d > 0)));
        items.add(item(ui::memoryStr, ui::toggleMemory, "GAME_SETTINGS_MEMORY_DESC"));
        items.add(item(ui::autoColonizeStr, ui::toggleAutoColonize, "GAME_SETTINGS_AUTOCOLONIZE_DESC"));
        items.add(item(ui::autoBombardStr, ui::toggleAutoBombard, "GAME_SETTINGS_AUTOBOMBARD_DESC"));
        items.add(AccessItem.of(() -> ui.backupTurnsStr().trim())
            .onAdjust(d -> ui.scrollBackupTurns(d > 0))
            .onToggle(ui::toggleBackupTurns)
            .detail(() -> t("GAME_SETTINGS_BACKUP_DESC") + " Left and Right arrows change the number of turns, Space turns backups on or off."));
        items.add(AccessItem.of(() -> ui.saveDirStr() + ", " + UserPreferences.saveDirectoryPath())
            .onActivate(ui::toggleSaveDir)
            .detail(() -> "Press Enter to open a standard Windows folder chooser. Your screen reader reads it directly; the accessibility layer is paused while it is open."));
        items.add(AccessItem.of(() -> t("SETTINGS_DEFAULT")).onActivate(() -> { ui.setToDefault(); speak("Default settings restored."); }));
        items.add(AccessItem.of("OK, close").onActivate(ui::close));
        return items;
    }
    @Override
    public boolean handleCommand(Command c, KeyEvent e) {
        if (c == Command.NAV_BACK) {
            ui.close();
            return true;
        }
        return super.handleCommand(c, e);
    }
}
