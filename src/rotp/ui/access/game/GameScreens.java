/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.game;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Function;
import rotp.ui.BasePanel;
import rotp.ui.RotPUI;
import rotp.ui.access.AccessScreen;
import rotp.ui.access.AccessibilityManager;
import rotp.ui.access.screens.*;
import rotp.ui.game.*;
import rotp.ui.main.MainUI;
import rotp.ui.tech.AllocateTechUI;

/**
 * Maps what the game is showing to an accessibility screen. Glass-pane
 * dialogs (game settings, new-game options, help, history...) come first
 * because they receive the keyboard before the panel underneath, exactly
 * as in RotPUI.keyPressed. Screens are created once per game panel and
 * reused.
 */
public class GameScreens implements AccessibilityManager.ScreenResolver {
    private final Map<Object, AccessScreen> cache = new IdentityHashMap<>();

    @SuppressWarnings("unchecked")
    private <T> AccessScreen get(T panel, Function<T, AccessScreen> make) {
        AccessScreen s = cache.get(panel);
        if (s == null) {
            s = make.apply(panel);
            cache.put(panel, s);
        }
        return s;
    }
    @Override
    public AccessScreen resolve() {
        RotPUI ui = RotPUI.instance();
        BasePanel glass = ui.glassPane();
        if (glass != null)
            return glassScreen(glass);
        BasePanel p = ui.selectedPanel();
        if (p == null)
            return null;
        return panelScreen(p);
    }
    private AccessScreen glassScreen(BasePanel p) {
        if (p instanceof StartOptionsUI)
            return get((StartOptionsUI) p, StartOptionsScreen::new);
        if (p instanceof GameSettingsUI)
            return get((GameSettingsUI) p, GameSettingsScreen::new);
        if (p instanceof HelpUI)
            return get((HelpUI) p, HelpScreen::new);
        if (p instanceof RaceIntroUI)
            return get(p, x -> new RaceIntroScreen());
        AccessScreen s = ExtraScreens.glass(this, p);
        if (s != null)
            return s;
        return get(p, x -> new GenericScreen(ExtraScreens.panelName(x),
                "This dialog is not described by the accessibility mod. Escape usually closes it."));
    }
    private AccessScreen panelScreen(BasePanel p) {
        if (p instanceof GameUI)
            return get((GameUI) p, MainMenuScreen::new);
        if (p instanceof SetupRaceUI)
            return get((SetupRaceUI) p, SetupRaceScreen::new);
        if (p instanceof SetupGalaxyUI)
            return get((SetupGalaxyUI) p, SetupGalaxyScreen::new);
        if (p instanceof LoadGameUI)
            return get((LoadGameUI) p, LoadGameScreen::new);
        if (p instanceof SaveGameUI)
            return get((SaveGameUI) p, SaveGameScreen::new);
        if (p instanceof MainUI)
            return get((MainUI) p, GalaxyMapAccessibility::new);
        if (p instanceof AllocateTechUI)
            return get((AllocateTechUI) p, ResearchAccessibility::new);
        AccessScreen s = ExtraScreens.panel(this, p);
        if (s != null)
            return s;
        return get(p, x -> new GenericScreen(ExtraScreens.panelName(x),
                "This screen is not described by the accessibility mod. Escape usually returns to the galaxy map."));
    }
    /** Cached screen for a panel; used by ExtraScreens. */
    <T> AccessScreen cached(T panel, Function<T, AccessScreen> make) { return get(panel, make); }
}
