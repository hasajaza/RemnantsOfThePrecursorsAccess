/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.screens;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import rotp.model.game.IGameOptions;
import rotp.ui.access.AccessItem;
import rotp.ui.access.AccessList;
import rotp.ui.access.AccessScreen;
import rotp.ui.game.StartOptionsUI;
import static rotp.ui.access.screens.Bases.BASE;

/** Advanced new-game options dialog. Labels and descriptions are the game's own texts. */
public class StartOptionsScreen extends AccessScreen {
    private final StartOptionsUI ui;

    public StartOptionsScreen(StartOptionsUI ui) {
        this.ui = ui;
        list = new AccessList("", this::items);
    }
    static IGameOptions o() { return BASE.newGameOptions(); }
    @Override
    public String name() { return "Advanced game options"; }
    @Override
    public String summary() { return "Left and Right arrows change a setting, Escape closes. " + list.currentSpoken(); }

    private AccessItem option(String labelKey, String descKey, Supplier<List<String>> opts, Supplier<String> get, Consumer<String> set) {
        return AccessItem.of(() -> BASE.text(labelKey, BASE.text(get.get())).trim())
            .onAdjust(d -> {
                OptionCycle.step(opts, get, set, d);
                ui.init();
                ui.repaint();
            })
            .detail(() -> BASE.text(descKey));
    }
    private List<AccessItem> items() {
        List<AccessItem> items = new ArrayList<>();
        items.add(option("SETTINGS_GALAXY_AGE", "SETTINGS_GALAXY_AGE_DESC", () -> o().galaxyAgeOptions(), () -> o().selectedGalaxyAge(), s -> o().selectedGalaxyAge(s)));
        items.add(option("SETTINGS_STAR_DENSITY", "SETTINGS_STAR_DENSITY_DESC", () -> o().starDensityOptions(), () -> o().selectedStarDensityOption(), s -> o().selectedStarDensityOption(s)));
        items.add(option("SETTINGS_NEBULAE", "SETTINGS_NEBULAE_DESC", () -> o().nebulaeOptions(), () -> o().selectedNebulaeOption(), s -> o().selectedNebulaeOption(s)));
        items.add(option("SETTINGS_PLANET_QUALITY", "SETTINGS_PLANET_QUALITY_DESC", () -> o().planetQualityOptions(), () -> o().selectedPlanetQualityOption(), s -> o().selectedPlanetQualityOption(s)));
        items.add(option("SETTINGS_TERRAFORMING", "SETTINGS_TERRAFORMING_DESC", () -> o().terraformingOptions(), () -> o().selectedTerraformingOption(), s -> o().selectedTerraformingOption(s)));
        items.add(option("SETTINGS_COLONIZING", "SETTINGS_COLONIZING_DESC", () -> o().colonizingOptions(), () -> o().selectedColonizingOption(), s -> o().selectedColonizingOption(s)));
        items.add(option("SETTINGS_RANDOM_EVENTS", "SETTINGS_RANDOM_EVENTS_DESC", () -> o().randomEventOptions(), () -> o().selectedRandomEventOption(), s -> o().selectedRandomEventOption(s)));
        items.add(option("SETTINGS_AI_HOSTILITY", "SETTINGS_AI_HOSTILITY_DESC", () -> o().aiHostilityOptions(), () -> o().selectedAIHostilityOption(), s -> o().selectedAIHostilityOption(s)));
        items.add(option("SETTINGS_COUNCIL_WIN", "SETTINGS_COUNCIL_DESC", () -> o().councilWinOptions(), () -> o().selectedCouncilWinOption(), s -> o().selectedCouncilWinOption(s)));
        items.add(option("SETTINGS_RANDOMIZE_AI", "SETTINGS_RANDOMIZE_AI_DESC", () -> o().randomizeAIOptions(), () -> o().selectedRandomizeAIOption(), s -> o().selectedRandomizeAIOption(s)));
        items.add(option("SETTINGS_AUTOPLAY", "SETTINGS_AUTOPLAY_DESC", () -> o().autoplayOptions(), () -> o().selectedAutoplayOption(), s -> o().selectedAutoplayOption(s)));
        items.add(option("SETTINGS_RESEARCH_RATE", "SETTINGS_RESEARCH_RATE_DESC", () -> o().researchRateOptions(), () -> o().selectedResearchRate(), s -> o().selectedResearchRate(s)));
        items.add(option("SETTINGS_WARP_SPEED", "SETTINGS_WARP_SPEED_DESC", () -> o().warpSpeedOptions(), () -> o().selectedWarpSpeedOption(), s -> o().selectedWarpSpeedOption(s)));
        items.add(option("SETTINGS_FUEL_RANGE", "SETTINGS_FUEL_RANGE_DESC", () -> o().fuelRangeOptions(), () -> o().selectedFuelRangeOption(), s -> o().selectedFuelRangeOption(s)));
        items.add(option("SETTINGS_TECH_TRADING", "SETTINGS_TECH_TRADING_DESC", () -> o().techTradingOptions(), () -> o().selectedTechTradeOption(), s -> o().selectedTechTradeOption(s)));
        items.add(AccessItem.of(() -> BASE.text("SETTINGS_DEFAULT")).onActivate(() -> { ui.setToDefault(); list.refresh(); speak("Default options restored."); }));
        items.add(AccessItem.of("OK, close").onActivate(ui::close));
        return items;
    }
    @Override
    public boolean handleCommand(rotp.ui.access.Command c, java.awt.event.KeyEvent e) {
        if (c == rotp.ui.access.Command.NAV_BACK) {
            ui.close();
            return true;
        }
        return super.handleCommand(c, e);
    }
}
