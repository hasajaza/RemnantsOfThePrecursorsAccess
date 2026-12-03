/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.game;

import rotp.ui.BasePanel;
import rotp.ui.ErrorUI;
import rotp.ui.GNNUI;
import rotp.ui.GalacticCouncilUI;
import rotp.ui.access.AccessScreen;
import rotp.ui.access.screens.CombatScreen;
import rotp.ui.access.screens.CouncilScreen;
import rotp.ui.access.screens.DiplomacyScreen;
import rotp.ui.access.screens.EventScreens;
import rotp.ui.access.screens.TechScreens;
import rotp.ui.combat.ShipBattleUI;
import rotp.ui.game.GameOverUI;
import rotp.ui.planets.ColonizePlanetUI;
import rotp.ui.planets.GroundBattleUI;
import rotp.ui.races.SabotageUI;
import rotp.ui.tech.DiplomaticMessageUI;
import rotp.ui.tech.DiscoverTechUI;
import rotp.ui.tech.SelectNewTechUI;

/** Screens for the remaining game panels (turn events, diplomacy, combat, management screens). */
final class ExtraScreens {
    private ExtraScreens() { }

    static String panelName(BasePanel p) {
        String n = p.getClass().getSimpleName();
        if (n.endsWith("UI"))
            n = n.substring(0, n.length()-2);
        return n.replaceAll("([a-z])([A-Z])", "$1 $2");
    }
    static AccessScreen glass(GameScreens gs, BasePanel p) {
        return ManagementScreens.glass(gs, p);
    }
    static AccessScreen panel(GameScreens gs, BasePanel p) {
        if (p instanceof SelectNewTechUI)
            return gs.cached((SelectNewTechUI) p, TechScreens.SelectNewTech::new);
        if (p instanceof DiscoverTechUI)
            return gs.cached((DiscoverTechUI) p, TechScreens.DiscoverTech::new);
        if (p instanceof DiplomaticMessageUI)
            return gs.cached((DiplomaticMessageUI) p, DiplomacyScreen::new);
        if (p instanceof GalacticCouncilUI)
            return gs.cached((GalacticCouncilUI) p, CouncilScreen::new);
        if (p instanceof ShipBattleUI)
            return gs.cached((ShipBattleUI) p, CombatScreen::new);
        if (p instanceof GNNUI)
            return gs.cached((GNNUI) p, EventScreens.News::new);
        if (p instanceof GroundBattleUI)
            return gs.cached((GroundBattleUI) p, EventScreens.GroundBattle::new);
        if (p instanceof ColonizePlanetUI)
            return gs.cached((ColonizePlanetUI) p, EventScreens.Colonize::new);
        if (p instanceof SabotageUI)
            return gs.cached((SabotageUI) p, EventScreens.Sabotage::new);
        if (p instanceof GameOverUI)
            return gs.cached((GameOverUI) p, EventScreens.GameOver::new);
        if (p instanceof ErrorUI)
            return gs.cached((ErrorUI) p, EventScreens.Error::new);
        return ManagementScreens.panel(gs, p);
    }
}
