/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.screens;

import java.util.ArrayList;
import java.util.List;
import rotp.model.empires.Race;
import rotp.model.game.IGameOptions;
import rotp.ui.access.AccessItem;
import rotp.ui.access.AccessList;
import rotp.ui.access.AccessScreen;
import rotp.ui.access.game.FleetActions;
import rotp.ui.game.SetupGalaxyUI;
import static rotp.ui.access.screens.Bases.BASE;

/** New game, step 2: galaxy, difficulty and opponents. Uses the SetupGalaxyUI methods behind each painted arrow. */
public class SetupGalaxyScreen extends AccessScreen {
    private final SetupGalaxyUI ui;

    public SetupGalaxyScreen(SetupGalaxyUI ui) {
        this.ui = ui;
        list = new AccessList("", this::items);
    }
    static IGameOptions opts() { return BASE.newGameOptions(); }
    static String t(String key) { return BASE.text(key); }

    @Override
    public String name() { return "New game, galaxy setup"; }
    @Override
    public String summary() {
        StringBuilder sb = new StringBuilder();
        sb.append(t(opts().selectedGalaxySize())).append(" ").append(t(opts().selectedGalaxyShape()))
          .append(" galaxy, ").append(opts().numberStarSystems()).append(" star systems, ")
          .append(t(opts().selectedGameDifficulty())).append(" difficulty, ")
          .append(opts().selectedNumberOpponents()).append(" opponents. ");
        if (opts().isAutoPlay())
            sb.append(BASE.text("SETTINGS_AUTOPLAY_WARNING")).append(" ");
        sb.append(list.currentSpoken());
        return sb.toString();
    }
    private List<AccessItem> items() {
        List<AccessItem> items = new ArrayList<>();
        items.add(AccessItem.of(() -> "Galaxy shape: " + t(opts().selectedGalaxyShape()))
            .onAdjust(d -> { if (d > 0) ui.nextGalaxyShape(true); else ui.prevGalaxyShape(true); }));
        if (opts().numGalaxyShapeOption1() > 0)
            items.add(AccessItem.of(() -> "Shape option: " + t(opts().selectedGalaxyShapeOption1()))
                .onAdjust(d -> { if (d > 0) ui.nextMapOption1(true); else ui.prevMapOption1(true); }));
        if (opts().numGalaxyShapeOption1() > 0 && opts().numGalaxyShapeOption2() > 0)
            items.add(AccessItem.of(() -> "Second shape option: " + t(opts().selectedGalaxyShapeOption2()))
                .onAdjust(d -> { if (d > 0) ui.nextMapOption2(true); else ui.prevMapOption2(true); }));
        items.add(AccessItem.of(() -> "Galaxy size: " + t(opts().selectedGalaxySize()) + ", "
                + opts().numberStarSystems() + " star systems, at most " + opts().maximumOpponentsOptions() + " opponents")
            .onAdjust(d -> { if (d > 0) ui.nextGalaxySize(true, true); else ui.prevGalaxySize(true, true); }));
        items.add(AccessItem.of(() -> "Difficulty: " + t(opts().selectedGameDifficulty()))
            .onAdjust(d -> { if (d > 0) ui.nextGameDifficulty(true); else ui.prevGameDifficulty(true); }));
        items.add(AccessItem.of(() -> "Opponent AI: " + t(opts().selectedOpponentAIOption()))
            .onAdjust(d -> { if (d > 0) ui.nextOpponentAI(true); else ui.prevOpponentAI(true); }));
        items.add(AccessItem.of(() -> "Number of opponents: " + opts().selectedNumberOpponents())
            .onAdjust(d -> { if (d > 0) ui.increaseOpponents(true); else ui.decreaseOpponents(true); }));
        int n = opts().selectedNumberOpponents();
        for (int i=0;i<n;i++) {
            final int opp = i;
            items.add(AccessItem.of(() -> "Opponent " + (opp+1) + ": " + opponentName(opp))
                .onAdjust(d -> { if (d > 0) ui.nextOpponent(opp, true); else ui.prevOpponent(opp, true); })
                .detail(() -> {
                    String r = opts().selectedOpponentRace(opp);
                    return r == null ? "A random race will be chosen." : SetupRaceScreen.raceDescription(Race.keyed(r));
                }));
            if (opts().selectableAI())
                items.add(AccessItem.of(() -> "Opponent " + (opp+1) + " AI: " + t(opts().specificOpponentAIOption(opp+1)))
                    .onAdjust(d -> { if (d > 0) ui.nextSpecificOpponentAI(opp, true); else ui.prevSpecificOpponentAI(opp, true); }));
        }
        items.add(AccessItem.of(() -> t("SETUP_BUTTON_SETTINGS") + ", advanced game options").onActivate(ui::goToOptions));
        items.add(AccessItem.of(() -> t("SETUP_BUTTON_START") + " game")
            .onActivate(() -> FleetActions.confirm("Start a new game: " + summaryLine() + "?", () -> {
                speak("Creating the galaxy. Please wait.");
                ui.startGame();
            })));
        items.add(AccessItem.of(() -> t("SETUP_BUTTON_BACK") + " to race selection").onActivate(ui::goToRaceSetup));
        return items;
    }
    static String opponentName(int i) {
        String r = opts().selectedOpponentRace(i);
        return r == null ? t("SETUP_OPPONENT_RANDOM") : Race.keyed(r).setupName();
    }
    static String summaryLine() {
        return Race.keyed(opts().selectedPlayerRace()).setupName() + ", " + t(opts().selectedGalaxySize()) + " "
                + t(opts().selectedGalaxyShape()) + " galaxy, " + t(opts().selectedGameDifficulty()) + ", "
                + opts().selectedNumberOpponents() + " opponents";
    }
    @Override
    public Object stateKey() { return opts().selectedNumberOpponents() + "/" + opts().numGalaxyShapeOption1() + "/" + opts().numGalaxyShapeOption2(); }
    @Override
    public void onStateChanged() { list.refresh(); }
}
