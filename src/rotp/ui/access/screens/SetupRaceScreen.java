/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.screens;

import java.util.ArrayList;
import java.util.List;
import rotp.model.empires.Race;
import rotp.ui.access.AccessItem;
import rotp.ui.access.AccessList;
import rotp.ui.access.AccessScreen;
import rotp.ui.access.Fmt;
import rotp.ui.game.SetupRaceUI;

/** New game, step 1: race, empire colour, leader and homeworld names. */
public class SetupRaceScreen extends AccessScreen {
    /** Names of the ten empire colours, in the order of MOO1GameOptions.randomizeColors(). */
    static final String[] COLOR_NAMES = { "blue", "brown", "green", "orange", "pink",
            "purple", "red", "teal", "yellow", "white" };
    private final SetupRaceUI ui;

    public SetupRaceScreen(SetupRaceUI ui) {
        this.ui = ui;
        list = new AccessList("", this::items);
    }
    @Override
    public String name() { return "New game, choose your race"; }
    @Override
    public String summary() {
        return "Selected race " + raceName() + ". " + list.currentSpoken();
    }
    static Race race() { return Race.keyed(g().newGameOptions().selectedPlayerRace()); }
    static String raceName() { return race().setupName(); }
    static String raceDescription(Race r) {
        return Fmt.sentences(r.setupName(), r.description1, r.description2,
                r.description3 == null ? "" : r.description3.replace("[race]", r.setupName()));
    }
    static String colorName(int i) {
        return i >= 0 && i < COLOR_NAMES.length ? COLOR_NAMES[i] : "colour " + (i+1);
    }
    private List<AccessItem> items() {
        List<AccessItem> items = new ArrayList<>();
        items.add(AccessItem.of(() -> "Race: " + raceName())
            .onAdjust(d -> {
                List<String> races = g().newGameOptions().startingRaceOptions();
                int i = races.indexOf(g().newGameOptions().selectedPlayerRace());
                int n = races.size();
                ui.selectRace(((i + d) % n + n) % n);
            })
            .detail(() -> raceDescription(race()))
            .data("race"));
        items.add(AccessItem.of(() -> "Race description: " + raceDescription(race())));
        items.add(AccessItem.of(() -> "Leader name: " + ui.accessLeaderName())
            .onActivate(() -> manager().startTextInput("Leader name", ui.accessLeaderName(), s -> {
                if (!s.isEmpty())
                    ui.accessLeaderName(s);
                speak("Leader name: " + ui.accessLeaderName());
            }, null))
            .detail(() -> "Press Enter to type a new name."));
        items.add(AccessItem.of(() -> "Homeworld name: " + ui.accessHomeWorldName())
            .onActivate(() -> manager().startTextInput("Homeworld name", ui.accessHomeWorldName(), s -> {
                if (!s.isEmpty())
                    ui.accessHomeWorldName(s);
                speak("Homeworld name: " + ui.accessHomeWorldName());
            }, null))
            .detail(() -> "Press Enter to type a new name."));
        items.add(AccessItem.of(() -> "Empire colour: " + colorName(g().newGameOptions().selectedPlayerColor()))
            .onAdjust(d -> {
                int n = COLOR_NAMES.length;
                int i = g().newGameOptions().selectedPlayerColor();
                ui.selectColor(((i + d) % n + n) % n);
            }));
        items.add(AccessItem.of(() -> "Next: galaxy setup").onActivate(ui::goToGalaxySetup));
        items.add(AccessItem.of(() -> "Back to main menu").onActivate(ui::goToMainMenu));
        return items;
    }
    static rotp.util.Base g() { return rotp.ui.access.screens.Bases.BASE; }
}
