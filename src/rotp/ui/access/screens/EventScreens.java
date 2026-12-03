/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.screens;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import rotp.model.empires.Empire;
import rotp.model.galaxy.StarSystem;
import rotp.ui.ErrorUI;
import rotp.ui.GNNUI;
import rotp.ui.RotPUI;
import rotp.ui.access.AccessItem;
import rotp.ui.access.AccessList;
import rotp.ui.access.AccessScreen;
import rotp.ui.access.Fmt;
import rotp.ui.access.game.GameKeys;
import rotp.ui.access.game.StarSystemAccessibility;
import rotp.ui.game.GameOverUI;
import rotp.ui.planets.ColonizePlanetUI;
import rotp.ui.planets.GroundBattleUI;
import rotp.ui.races.SabotageUI;
import static rotp.ui.access.screens.Bases.BASE;

/** Screens for turn events: news, invasions, colonization, sabotage, game over and errors. */
public final class EventScreens {
    private EventScreens() { }

    /** Galactic News Network bulletin. */
    public static class News extends AccessScreen {
        private final GNNUI ui;
        public News(GNNUI ui) {
            this.ui = ui;
            list = new AccessList("", this::items);
        }
        @Override
        public String name() { return Fmt.clean(BASE.text("GNN_TITLE")); }
        String text() {
            List<String> parts = new ArrayList<>();
            parts.add(Fmt.clean(ui.accessMessage()));
            List<Empire> emps = ui.accessEmpires();
            if (emps != null) {
                int rows = Math.min(5, emps.size());
                for (int i=0;i<rows;i++)
                    parts.add(Fmt.clean(emps.get(i).replaceTokens(BASE.text("GNN_EMPIRE_RANKING", BASE.str(i+1)), "empire")));
            }
            return Fmt.sentences(parts);
        }
        @Override
        public String summary() { return text() + " Press Enter to continue."; }
        private List<AccessItem> items() {
            List<AccessItem> items = new ArrayList<>();
            items.add(AccessItem.of("Continue").onActivate(ui::accessContinue));
            items.add(AccessItem.of(this::text));
            return items;
        }
        @Override
        public Object stateKey() { return ui.accessMessage(); }
        @Override
        public void onStateChanged() { list.refresh(); list.index(0); announce(); }
    }

    /** Ground combat after troops land. */
    public static class GroundBattle extends AccessScreen {
        private final GroundBattleUI ui;
        public GroundBattle(GroundBattleUI ui) {
            this.ui = ui;
            list = new AccessList("", this::items);
        }
        @Override
        public String name() { return "Ground battle"; }
        String forces() {
            Empire a = ui.accessAttacker(), d = ui.accessDefender();
            String an = a == null ? "Attackers" : a.raceName() + " attackers";
            String dn = d == null ? "defenders" : d.raceName() + " defenders";
            return an + ": " + ui.accessAttackers() + ". " + Fmt.clean(ui.accessAttackerArmor()) + ". "
                 + dn + ": " + ui.accessDefenders() + ". " + Fmt.clean(ui.accessDefenderArmor()) + ".";
        }
        String status() {
            switch (ui.accessPhase()) {
                case "landing": return Fmt.sentences(Fmt.clean(ui.accessTitle()), Fmt.clean(ui.accessSubtitle()), forces(), "Troops are landing. Press Enter to start the battle.");
                case "battle":  return "The battle is being fought. Press Enter to see the result immediately.";
                case "result":
                    return Fmt.sentences(ui.accessAttackers() > 0 ? "The attackers have won." : "The defenders have held.", forces(), "Press Enter to continue.");
                default:        return Fmt.clean(ui.accessTitle());
            }
        }
        @Override
        public String summary() { return status(); }
        private List<AccessItem> items() {
            List<AccessItem> items = new ArrayList<>();
            items.add(AccessItem.of("Continue").onActivate(() -> GameKeys.press(KeyEvent.VK_SPACE)));
            items.add(AccessItem.of(this::forces));
            return items;
        }
        @Override
        public Object stateKey() { return ui.accessPhase() + "/" + ui.accessTitle(); }
        @Override
        public void onStateChanged() { list.refresh(); list.index(0); speak(status()); }
    }

    /** Colony ship lands: name the new colony. */
    public static class Colonize extends AccessScreen {
        private final ColonizePlanetUI ui;
        public Colonize(ColonizePlanetUI ui) {
            this.ui = ui;
            list = new AccessList("", this::items);
        }
        @Override
        public String name() { return "New colony"; }
        @Override
        public String summary() {
            StarSystem s = ui.accessSystem();
            return (s == null ? "" : "Colonizing " + StarSystemAccessibility.name(s) + ". "
                    + StarSystemAccessibility.planetType(s) + ". ") + list.currentSpoken();
        }
        private List<AccessItem> items() {
            List<AccessItem> items = new ArrayList<>();
            items.add(AccessItem.of(() -> "Colony name: " + ui.accessName())
                .onActivate(() -> manager().startTextInput("Colony name", ui.accessName(), s -> {
                    if (!s.isEmpty())
                        ui.accessName(s);
                    speak("Colony name: " + ui.accessName() + ". Choose Found colony to finish.");
                }, null)));
            items.add(AccessItem.of("Found colony").onActivate(() -> {
                speak("Colony " + ui.accessName() + " founded.");
                ui.accessFinish();
            }));
            return items;
        }
    }

    /** Spy sabotage mission: choose a target system and an action, then hear the result. */
    public static class Sabotage extends AccessScreen {
        private final SabotageUI ui;
        public Sabotage(SabotageUI ui) {
            this.ui = ui;
            list = new AccessList("", this::items);
        }
        @Override
        public String name() { return "Sabotage mission"; }
        @Override
        public String summary() {
            switch (ui.accessState()) {
                case SabotageUI.ACCESS_REQUEST:
                    return Fmt.clean(ui.accessPrompt()) + " Target: " + StarSystemAccessibility.name(ui.systemToDisplay()) + ". " + list.currentSpoken();
                case SabotageUI.ACCESS_RESULTS:
                    return Fmt.clean(ui.accessResult()) + " Press Enter to continue.";
                default:
                    return "Sabotage in progress. Press Enter to see the result.";
            }
        }
        static String targetLine(StarSystem s) {
            Empire pl = BASE.player();
            int id = s.id;
            return StarSystemAccessibility.name(s) + ", population " + pl.sv.population(id) + ", factories "
                    + pl.sv.factories(id) + ", missile bases " + pl.sv.bases(id) + ", shield " + pl.sv.shieldLevel(id);
        }
        private List<AccessItem> items() {
            List<AccessItem> items = new ArrayList<>();
            if (ui.accessState() == SabotageUI.ACCESS_REQUEST) {
                items.add(AccessItem.of(() -> "Target system: " + targetLine(ui.systemToDisplay()))
                    .onActivate(this::chooseTarget)
                    .detail(() -> "Press Enter to choose another target system of this empire."));
                items.add(AccessItem.of(() -> "1: " + Fmt.clean(BASE.text("SABOTAGE_BUTTON_FACTORIES"))).onActivate(ui::destroyFactories));
                items.add(AccessItem.of(() -> "2: " + Fmt.clean(BASE.text("SABOTAGE_BUTTON_BASES"))).onActivate(ui::destroyBases));
                items.add(AccessItem.of(() -> "3: " + Fmt.clean(BASE.text("SABOTAGE_BUTTON_REBELLION"))).onActivate(ui::inciteRebellion));
                items.add(AccessItem.of(() -> "4: " + Fmt.clean(BASE.text("SABOTAGE_BUTTON_NO_ACTION"))).onActivate(ui::cancelMission));
            }
            else
                items.add(AccessItem.of("Continue").onActivate(ui::accessContinue));
            return items;
        }
        private void chooseTarget() {
            Empire target = ui.accessMission().target();
            Empire pl = BASE.player();
            List<StarSystem> systems = new ArrayList<>();
            for (int i=0;i<BASE.galaxy().numStarSystems();i++) {
                if (pl.sv.empire(i) == target)
                    systems.add(BASE.galaxy().system(i));
            }
            rotp.ui.access.AccessMenu m = new rotp.ui.access.AccessMenu("Target systems of " + target.name(), () -> {
                List<AccessItem> items = new ArrayList<>();
                for (StarSystem s : systems)
                    items.add(AccessItem.of(() -> targetLine(s)).onActivate(() -> {
                        ui.accessSelectTarget(s);
                        speak("Target: " + StarSystemAccessibility.name(s));
                    }));
                return items;
            }).closeOnActivate(true);
            manager().openMenu(m);
        }
        @Override
        public Object stateKey() { return ui.accessState(); }
        @Override
        public void onStateChanged() { list.refresh(); list.index(0); announce(); }
    }

    /** End of the game. */
    public static class GameOver extends AccessScreen {
        private final GameOverUI ui;
        public GameOver(GameOverUI ui) {
            this.ui = ui;
            list = new AccessList("", this::items);
        }
        @Override
        public String name() { return "Game over"; }
        @Override
        public String summary() { return Fmt.sentences(Fmt.clean(ui.gameOverTitle()), Fmt.clean(ui.accessText())) + " " + list.currentSpoken(); }
        private List<AccessItem> items() {
            List<AccessItem> items = new ArrayList<>();
            items.add(AccessItem.of(() -> Fmt.clean(BASE.text("GAME_OVER_EXIT"))).onActivate(() -> {
                if (!ui.textFinished())
                    speak("Please wait a moment.");
                else
                    ui.accessExit();
            }));
            items.add(AccessItem.of(() -> Fmt.clean(BASE.text("GAME_OVER_REPLAY")) + ", galaxy history").onActivate(() ->
                RotPUI.instance().selectHistoryPanel(BASE.player().id, true)));
            return items;
        }
    }

    /** The game's error screen. */
    public static class Error extends AccessScreen {
        private final ErrorUI ui;
        public Error(ErrorUI ui) { this.ui = ui; }
        @Override
        public String name() { return "An error has occurred"; }
        @Override
        public String summary() {
            Throwable t = ui.accessException();
            return (t == null ? "" : t.toString() + ". ")
                + "The recent.rotp save file can help the developers fix the problem. Press Escape to continue.";
        }
    }
}
