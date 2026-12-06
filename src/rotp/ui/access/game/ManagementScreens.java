/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.game;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import rotp.model.empires.Empire;
import rotp.model.empires.EmpireStatus;
import rotp.model.empires.EmpireView;
import rotp.model.empires.SpyNetwork;
import rotp.model.galaxy.ShipFleet;
import rotp.model.galaxy.StarSystem;
import rotp.model.ships.ShipComponent;
import rotp.model.ships.ShipDesign;
import rotp.model.ships.ShipDesignLab;
import rotp.model.ships.ShipManeuver;
import rotp.ui.BasePanel;
import rotp.ui.RotPUI;
import rotp.ui.access.AccessItem;
import rotp.ui.access.AccessList;
import rotp.ui.access.AccessMenu;
import rotp.ui.access.AccessScreen;
import rotp.ui.access.AccessibilityManager;
import rotp.ui.access.Command;
import rotp.ui.access.Fmt;
import rotp.ui.access.speech.SpeechManager;
import rotp.ui.design.DesignUI;
import rotp.ui.diplomacy.DialogueManager;
import rotp.ui.diplomacy.DiplomaticMessage;
import rotp.ui.fleets.FleetUI;
import rotp.ui.history.HistoryUI;
import rotp.ui.map.SystemsUI;
import rotp.ui.planets.PlanetsUI;
import rotp.ui.races.RacesUI;
import static rotp.ui.access.game.G.g;

/**
 * Management screens reached from the galaxy map with the game's own keys:
 * C colonies, S systems, F fleets, D ship design, R races. Each is a list
 * built from the player's own data; Enter opens the actions, which use the
 * same model calls as the original panels. Escape goes back to the map
 * through the game's own Escape handling.
 */
final class ManagementScreens {
    private ManagementScreens() { }

    static AccessScreen glass(GameScreens gs, BasePanel p) {
        if (p instanceof HistoryUI)
            return gs.cached((HistoryUI) p, x -> new HistoryScreen());
        return null;
    }
    static AccessScreen panel(GameScreens gs, BasePanel p) {
        if (p instanceof PlanetsUI)
            return gs.cached((PlanetsUI) p, x -> new ColoniesScreen());
        if (p instanceof SystemsUI)
            return gs.cached((SystemsUI) p, x -> new SystemsScreen());
        if (p instanceof FleetUI)
            return gs.cached((FleetUI) p, x -> new FleetsScreen());
        if (p instanceof RacesUI)
            return gs.cached((RacesUI) p, x -> new RacesScreen());
        if (p instanceof DesignUI)
            return gs.cached((DesignUI) p, x -> new DesignScreen());
        return null;
    }

    static AccessibilityManager manager() { return AccessibilityManager.instance(); }
    static void say(String s) { SpeechManager.instance().say(s); }
    static Empire pl() { return g.player(); }
    static void repaint() {
        try { RotPUI.instance().repaint(); } catch (Throwable t) { }
    }

    /** A list screen; keys it does not use (Escape, the game's letters) reach the game. */
    abstract static class ListScreen extends AccessScreen {
        private final String name;
        ListScreen(String name, String listTitle, Supplier<List<AccessItem>> items) {
            this.name = name;
            list = new AccessList(listTitle, items);
        }
        @Override
        public String name() { return name; }
        @Override
        public String summary() {
            list.refresh();
            return list.isEmpty() ? "Empty list." : list.introduction();
        }
        @Override
        public List<String> actions() {
            List<String> a = super.actions();
            a.add("Escape: back to the galaxy map");
            return a;
        }
        @Override
        public boolean handleCommand(Command c, KeyEvent e) {
            if (c == Command.NAV_NEXT_GROUP || c == Command.NAV_PREV_GROUP)
                return true;
            return super.handleCommand(c, e);
        }
    }

    // ------------------------------------------------------------------
    // colonies (C)
    // ------------------------------------------------------------------
    static final class ColoniesScreen extends ListScreen {
        ColoniesScreen() {
            super("Colonies", "Your colonies", ColoniesScreen::items);
        }
        static List<AccessItem> items() {
            List<AccessItem> items = new ArrayList<>();
            items.add(AccessItem.of(() -> "Empire totals")
                .detail(GameStatusAccessibility::colonySummary)
                .onActivate(() -> SpeechManager.instance().force(GameStatusAccessibility.colonySummary())));
            items.add(AccessItem.of(() -> "Treasury " + Fmt.bc(pl().totalReserve()) + ", reserve tax " + pl().empireTaxLevel() + " percent")
                .detail(FinanceAccessibility::report)
                .onActivate(FinanceAccessibility::openTreasuryMenu));
            for (StarSystem s : pl().orderedColonies()) {
                items.add(AccessItem.of(() -> colonyLine(s))
                    .detail(() -> PlanetAccessibility.colonyOverview(s))
                    .data(s)
                    .onActivate(() -> openColonyMenu(s)));
            }
            return items;
        }
        @Override
        public List<String> actions() {
            List<String> a = super.actions();
            a.add(1, "Enter on a colony: spending, ship building, missile bases and sending treasury funds to that colony");
            a.add(2, "Enter on Treasury: finance report, reserve tax and the option to tax only fully developed colonies");
            a.add(3, "F8: full colony overview");
            return a;
        }
    }
    static String colonyLine(StarSystem s) {
        List<String> p = new ArrayList<>();
        p.add(StarSystemAccessibility.name(s));
        try {
            rotp.model.colony.Colony c = s.colony();
            p.add("population " + Math.round(c.population()) + " of " + Math.round(c.planet().currentSize()));
            p.add("factories " + Math.round(c.industry().factories()));
            p.add("production " + Math.round(c.totalIncome()));
            String d = PlanetAccessibility.designName(c);
            if (c.shipyard().allocation() > 0 && !d.isEmpty())
                p.add("building " + d);
        }
        catch (Throwable t) { AccessibilityManager.report(t); }
        return Fmt.join(p, ", ");
    }
    static void openColonyMenu(StarSystem s) {
        AccessMenu m = new AccessMenu("Colony " + StarSystemAccessibility.name(s),
                () -> PlanetAccessibility.colonyItems(s));
        manager().openMenu(m);
    }

    // ------------------------------------------------------------------
    // systems (S)
    // ------------------------------------------------------------------
    static final class SystemsScreen extends AccessScreen {
        private int view = 0;
        private static final String[] VIEWS = { "Explored systems", "Colonization targets", "Alien colonies" };
        SystemsScreen() {
            list = new AccessList(VIEWS[0], this::items);
        }
        @Override
        public String name() { return "Systems"; }
        @Override
        public String summary() {
            list.refresh();
            return VIEWS[view] + ", " + Fmt.plural(list.size(), "item") + (list.isEmpty() ? "" : ". " + list.currentSpoken());
        }
        List<AccessItem> items() {
            List<AccessItem> items = new ArrayList<>();
            List<StarSystem> systems = new ArrayList<>();
            for (StarSystem s : GalaxyMapAccessibility.allSystems()) {
                if (!StarSystemAccessibility.scouted(s))
                    continue;
                boolean keep;
                switch (view) {
                    case 1: keep = StarSystemAccessibility.isColonizationTarget(s); break;
                    case 2: {
                        Empire e = pl().sv.empire(s.id);
                        keep = e != null && e != pl();
                        break;
                    }
                    default: keep = true;
                }
                if (keep)
                    systems.add(s);
            }
            systems.sort(GalaxyMapAccessibility.byDistance());
            for (StarSystem s : systems)
                items.add(AccessItem.of(() -> StarSystemAccessibility.shortLine(s, false))
                    .detail(() -> StarSystemAccessibility.full(s))
                    .data(s)
                    .onActivate(() -> {
                        if (s.colony() != null && s.colony().empire() == pl())
                            openColonyMenu(s);
                        else
                            SpeechManager.instance().force(StarSystemAccessibility.full(s));
                    }));
            return items;
        }
        @Override
        public List<String> actions() {
            List<String> a = super.actions();
            a.add("Page Up and Page Down: switch between explored systems, colonization targets and alien colonies");
            a.add("Enter: colony actions for your own systems, full details for others");
            a.add("Escape: back to the galaxy map");
            return a;
        }
        @Override
        public boolean handleCommand(Command c, KeyEvent e) {
            if (c == Command.NAV_NEXT_GROUP || c == Command.NAV_PREV_GROUP) {
                view = (view + (c == Command.NAV_NEXT_GROUP ? 1 : VIEWS.length - 1)) % VIEWS.length;
                list.title(VIEWS[view]);
                list.refresh();
                list.index(0);
                speak(summary());
                return true;
            }
            return super.handleCommand(c, e);
        }
    }

    // ------------------------------------------------------------------
    // fleets (F)
    // ------------------------------------------------------------------
    static final class FleetsScreen extends ListScreen {
        FleetsScreen() {
            super("Fleets", "Your fleets", FleetsScreen::items);
        }
        static List<AccessItem> items() {
            List<AccessItem> items = new ArrayList<>();
            for (ShipFleet fl : pl().orderedFleets()) {
                if (!fl.isActive())
                    continue;
                items.add(AccessItem.of(() -> FleetAccessibility.brief(fl))
                    .detail(() -> FleetAccessibility.full(fl))
                    .data(fl)
                    .onActivate(() -> FleetActions.openFleetMenu(null, fl)));
            }
            return items;
        }
        @Override
        public List<String> actions() {
            List<String> a = super.actions();
            a.add(1, "Enter on a fleet: fleet orders, choose ships and destination");
            return a;
        }
    }

    // ------------------------------------------------------------------
    // races, diplomacy and spies (R)
    // ------------------------------------------------------------------
    static final class RacesScreen extends ListScreen {
        RacesScreen() {
            super("Races and diplomacy", "Empires", RacesScreen::items);
        }
        static List<AccessItem> items() {
            List<AccessItem> items = new ArrayList<>();
            Empire p = pl();
            items.add(AccessItem.of(() -> "Your empire, " + p.raceName() + ", internal security " + securityLabel())
                .detail(() -> statusLine(p, p))
                .onActivate(RacesScreen::openOwnMenu));
            for (Empire e : p.contactedEmpires()) {
                items.add(AccessItem.of(() -> GameStatusAccessibility.empireLine(e) + spiesShort(e))
                    .detail(() -> statusLine(p, e))
                    .data(e)
                    .onActivate(() -> openEmpireMenu(e)));
            }
            return items;
        }
        @Override
        public List<String> actions() {
            List<String> a = super.actions();
            a.add(1, "Enter on an empire: leader, attitude toward you, trade, foreign relations, incidents, known technologies, ship designs seen, diplomatic audience, diplomats, spy mission and spy spending");
            a.add(2, "Enter on your empire: internal security spending");
            a.add(3, "F8: strength comparison from the latest intelligence");
            return a;
        }
        static String securityLabel() {
            Empire p = pl();
            if (!p.inRangeOfAnyEmpire())
                return "set to " + Fmt.pct(p.requestedSecurityCostPct() * 2) + ", no effect and no cost until another empire is in range";
            return Math.round(p.totalInternalSecurityPct() * 100) + " percent, costs " + Fmt.pct(p.internalSecurityCostPct()) + " of production";
        }
        /** What adds to the chance of catching enemy spies, as SpyNetwork.overallSecurityAdj computes it. */
        static String securityDetail() {
            Empire p = pl();
            String s = "Internal security makes enemy spies easier to catch, at your colonies' expense. Left and Right arrows change the spending, from 0 to 20 percent; the cost is half of that share of production. ";
            s += "Your race's security bonus: " + Fmt.pct(p.internalSecurityAdj()) + ". ";
            s += p.totalTradeTreaties() == 0 ? "You have no trade treaty, which adds 10 percent." : "Having no trade treaty would add 10 percent.";
            return s;
        }
        /** Rebels in the player's colonies. */
        static String rebellionReport() {
            Empire p = pl();
            List<String> parts = new ArrayList<>();
            float rebelling = 0, total = 0;
            for (StarSystem s : p.allColonizedSystems()) {
                rotp.model.colony.Colony c = s.colony();
                if (c == null)
                    continue;
                total += c.population();
                if (c.inRebellion()) {
                    rebelling += c.population();
                    parts.add(StarSystemAccessibility.name(s) + " in rebellion, " + c.rebels() + " million rebels");
                }
                else if (c.rebels() > 0)
                    parts.add(StarSystemAccessibility.name(s) + ", " + c.rebels() + " million rebels");
            }
            if (parts.isEmpty())
                return "Rebellion: no rebels in your colonies";
            return "Rebellion: " + Fmt.join(parts, "; ") + ". Population of rebelling colonies " + Fmt.integer(rebelling) + " of " + Fmt.integer(total) + " million";
        }
        static String spiesShort(Empire e) {
            EmpireView v = pl().viewForEmpire(e);
            if (v == null)
                return "";
            try {
                return ", " + Fmt.clean(v.spies().numSpiesLabel()) + " spies, mission " + Fmt.clean(v.spies().missionName());
            }
            catch (Throwable t) { return ""; }
        }
        static final String[] STATUS_NAMES = { "Fleet strength", "Population", "Technology", "Planets", "Production", "Total power" };
        static final int[] STATUS_CATS = { EmpireStatus.FLEET, EmpireStatus.POPULATION, EmpireStatus.TECHNOLOGY,
                EmpireStatus.PLANETS, EmpireStatus.PRODUCTION, EmpireStatus.POWER };
        /** The values of the races status panel, as the player last saw them. */
        static String statusLine(Empire viewer, Empire e) {
            List<String> parts = new ArrayList<>();
            parts.add(e == viewer ? "Your empire, " + e.raceName() : e.raceName());
            try {
                int age = e.status().age(viewer);
                for (int i=0;i<STATUS_CATS.length;i++) {
                    int v = e.status().lastViewValue(viewer, STATUS_CATS[i]);
                    int mine = viewer.status().lastViewValue(viewer, STATUS_CATS[i]);
                    if (v < 0)
                        parts.add(STATUS_NAMES[i] + ": no data");
                    else if (e == viewer)
                        parts.add(STATUS_NAMES[i] + " " + v);
                    else
                        parts.add(STATUS_NAMES[i] + " " + v + ", yours " + mine);
                }
                if (e != viewer && age > 0)
                    parts.add("Intelligence is " + Fmt.turns(age) + " old");
            }
            catch (Throwable t) { AccessibilityManager.report(t); }
            return Fmt.sentences(parts);
        }
        static void openOwnMenu() {
            Empire p = pl();
            AccessMenu m = new AccessMenu("Your empire", () -> {
                List<AccessItem> items = new ArrayList<>();
                items.add(AccessItem.of(() -> "Internal security: " + securityLabel())
                    .onAdjust(d -> {
                        int old = p.internalSecurity();
                        if (d > 0) p.increaseInternalSecurity(); else p.decreaseInternalSecurity();
                        if (old == p.internalSecurity()) g.misClick(); else g.softClick();
                        repaint();
                    })
                    .detail(RacesScreen::securityDetail));
                items.add(AccessItem.of(RacesScreen::rebellionReport)
                    .detail(() -> rebellionReport() + ". Enemy spies incite rebels. A colony rebels when they reach half its population and then produces nothing until troops sent from another colony defeat them."));
                items.add(AccessItem.of(() -> "Strength overview").detail(() -> statusLine(p, p)));
                items.add(AccessItem.of(() -> RacesInfo.leader(p)));
                items.add(AccessItem.of(() -> "Total trade income " + Math.round(p.totalTradeIncome()) + " BC per year, " + Fmt.plural(p.totalTradeTreaties(), "trade treaty", "trade treaties")));
                items.add(RacesInfo.playerIncidentsItem());
                return items;
            });
            manager().openMenu(m);
        }
        static void openEmpireMenu(Empire e) {
            Empire p = pl();
            EmpireView v = p.viewForEmpire(e);
            if (v == null) {
                say("No contact with " + e.raceName() + ".");
                return;
            }
            AccessMenu m = new AccessMenu(e.raceName(), () -> {
                List<AccessItem> items = new ArrayList<>();
                items.add(AccessItem.of(() -> GameStatusAccessibility.empireLine(e)).detail(() -> statusLine(p, e)));
                // what the diplomacy, intelligence and military tabs of the game show
                items.add(AccessItem.of(() -> RacesInfo.leader(e)));
                items.add(AccessItem.of(() -> RacesInfo.attitude(e)));
                items.add(AccessItem.of(() -> RacesInfo.trade(e)));
                items.add(AccessItem.of(() -> RacesInfo.foreignRelations(e)));
                items.add(RacesInfo.incidentsItem(e));
                items.add(RacesInfo.techItem(e));
                items.add(RacesInfo.designsItem(e));
                items.add(AccessItem.of(() -> "Strength comparison").detail(() -> statusLine(p, e)).onActivate(() -> SpeechManager.instance().force(statusLine(p, e))));
                items.add(AccessItem.of(() -> v.embassy().diplomatGone() ? "Embassy closed, reopen it" : "Request a diplomatic audience")
                    .onActivate(() -> {
                        if (v.embassy().diplomatGone()) {
                            v.embassy().reopenEmbassy();
                            repaint();
                            say("Embassy reopened.");
                            return;
                        }
                        if (!v.diplomats()) {
                            say("No diplomatic contact with " + e.raceName() + " at the moment.");
                            return;
                        }
                        manager().closeAllMenus();
                        DiplomaticMessage.show(e.viewForEmpire(p), DialogueManager.DIPLOMACY_MAIN_MENU);
                    })
                    .detail(() -> "Opens the diplomacy dialog, where you can propose treaties, trade, technology exchange, threats and war."));
                items.add(AccessItem.of(() -> v.embassy().diplomatGone() ? "Diplomat recalled" : "Diplomat present, recall them")
                    .onActivate(() -> {
                        if (v.embassy().diplomatGone()) {
                            v.embassy().reopenEmbassy();
                            say("Diplomat reinstated.");
                        }
                        else {
                            v.embassy().closeEmbassy();
                            say("Diplomat recalled.");
                        }
                        repaint();
                    }));
                SpyNetwork spies = v.spies();
                items.add(AccessItem.of(() -> "Spy mission: " + Fmt.clean(spies.missionName()))
                    .onAdjust(d -> { if (d > 0) spies.nextMission(); else spies.prevMission(); g.softClick(); repaint(); })
                    .detail(() -> "Hide keeps spies quiet, espionage steals technology, sabotage damages the empire. Left and Right arrows change the mission."));
                items.add(AccessItem.of(() -> "Spy spending: " + Math.round(spies.allocationPct() * 100) + " percent, "
                        + Fmt.clean(spies.numSpiesLabel()) + " spies, " + Fmt.clean(spies.newSpiesExpected()))
                    .onAdjust(d -> {
                        int old = spies.allocation();
                        if (d > 0) spies.increaseSpending(); else spies.decreaseSpending();
                        if (old == spies.allocation()) g.misClick(); else g.softClick();
                        repaint();
                    })
                    .detail(() -> "Share of production spent on training spies for this empire. Left and Right arrows change it."));
                items.add(AccessItem.of(() -> "Maximum spies: " + spies.maxSpies())
                    .onAdjust(d -> { if (d > 0) spies.increaseMaxSpies(); else spies.decreaseMaxSpies(); repaint(); }));
                return items;
            });
            manager().openMenu(m);
        }
    }

    // ------------------------------------------------------------------
    // ship design (D)
    // ------------------------------------------------------------------
    static final class DesignScreen extends ListScreen {
        DesignScreen() {
            super("Ship design", "Design slots", DesignScreen::items);
        }
        static ShipDesignLab lab() { return pl().shipLab(); }
        static List<AccessItem> items() {
            List<AccessItem> items = new ArrayList<>();
            for (int i=0;i<ShipDesignLab.MAX_DESIGNS;i++) {
                final int slot = i;
                items.add(AccessItem.of(() -> {
                        ShipDesign d = lab().design(slot);
                        if (d.active())
                            return "Slot " + (slot+1) + ": " + ShipAccessibility.brief(d) + ", " + Fmt.plural(count(d), "ship") + " in service";
                        return "Slot " + (slot+1) + ": empty, create a new design";
                    })
                    .detail(() -> {
                        ShipDesign d = lab().design(slot);
                        return d.active() ? ShipAccessibility.full(d) : "Empty slot. Enter opens the design editor.";
                    })
                    .onActivate(() -> {
                        ShipDesign d = lab().design(slot);
                        if (d.active())
                            openDesignMenu(d);
                        else
                            openEditor(d);
                    }));
            }
            return items;
        }
        @Override
        public List<String> actions() {
            List<String> a = super.actions();
            a.add(1, "Enter on a design: details, rename or scrap");
            a.add(2, "Enter on an empty slot: design a new ship");
            return a;
        }
        static int count(ShipDesign d) {
            try { return g.galaxy().ships.shipDesignCount(pl().id, d.id()); }
            catch (Throwable t) { return 0; }
        }
        static void refreshUI() {
            try { DesignUI.instance.init(); } catch (Throwable t) { }
            repaint();
        }
        static void openDesignMenu(ShipDesign d) {
            AccessMenu m = new AccessMenu(d.name(), () -> {
                List<AccessItem> items = new ArrayList<>();
                items.add(AccessItem.of(() -> ShipAccessibility.brief(d)).detail(() -> ShipAccessibility.full(d)));
                items.add(AccessItem.of("Rename design").onActivate(() ->
                    manager().startTextInput("New name for " + d.name(), d.name(), text -> {
                        if (!text.trim().isEmpty()) {
                            d.name(text.trim());
                            refreshUI();
                            say("Design renamed to " + d.name() + ".");
                        }
                        else
                            say("Name unchanged.");
                    }, () -> say("Cancelled."))));
                items.add(AccessItem.of("Scrap design")
                    .enabledWhen(() -> lab().canScrapADesign())
                    .onActivate(() -> {
                        int n = count(d);
                        String q = "Scrap " + d.name() + "? " + (n == 0 ? "No ships of this design exist."
                                : Fmt.plural(n, "ship") + " will be scrapped for " + Math.round(d.scrapValue(n)) + " BC.");
                        FleetActions.confirm(q, () -> {
                            lab().scrapDesign(d);
                            pl().recalcPlanetaryProduction();
                            refreshUI();
                            manager().closeAllMenus();
                            say(d.name() + " scrapped.");
                        });
                    })
                    .detail(() -> lab().canScrapADesign() ? "Removes the design and all ships of it, refunding part of their cost."
                            : "Scrapping is not possible: at least one design must remain."));
                return items;
            });
            manager().openMenu(m);
        }

        /** Space, cost and speed of a design being edited. */
        static String designStatus(ShipDesign d) {
            List<String> p = new ArrayList<>();
            p.add(ShipAccessibility.sizeName(d) + " hull");
            p.add("space used " + Math.round(d.spaceUsed()) + " of " + Math.round(d.totalSpace()));
            if (!d.validConfiguration())
                p.add("too many components, the design cannot be created");
            try { d.recalculateCost(); p.add("cost " + d.cost() + " BC"); } catch (Throwable t) { }
            try { p.add("warp " + d.warpSpeed() + ", combat speed " + d.combatSpeed()); } catch (Throwable t) { }
            try { p.add("hit points " + Math.round(d.hits())); } catch (Throwable t) { }
            return Fmt.join(p, ", ");
        }
        static String comp(ShipComponent c, ShipDesign d) {
            if (c == null || c.isNone())
                return "none";
            String s = c.name();
            try { s += ", space " + Math.round(c.space(d)) + ", cost " + Math.round(c.cost(d)) + " BC"; } catch (Throwable t) { }
            return s;
        }
        /** How many weapons of bank b fit in the space left. */
        static String maxFit(ShipDesign d, int b) {
            try {
                if (d.weapon(b).isNone())
                    return "";
                float each = d.weapon(b).space(d);
                if (each <= 0)
                    return "";
                int n = (int) Math.floor(d.availableSpaceForWeaponSlot(b) / each);
                return ", at most " + Math.max(0, n) + " fit";
            }
            catch (Throwable t) { return ""; }
        }
        static <T> boolean step(List<T> options, T current, int dir, java.util.function.Consumer<T> set) {
            int i = options.indexOf(current) + dir;
            if (i < 0 || i >= options.size()) {
                g.misClick();
                return false;
            }
            set.accept(options.get(i));
            g.softClick();
            repaint();
            return true;
        }
        static void openEditor(ShipDesign d) {
            ShipDesignLab lab = lab();
            AccessMenu m = new AccessMenu("Design editor", () -> {
                List<AccessItem> items = new ArrayList<>();
                items.add(AccessItem.of(() -> designStatus(d)).detail(() -> designStatus(d)
                        + ". Use Left and Right arrows on each component to change it."));
                items.add(AccessItem.of(() -> "Hull size: " + ShipAccessibility.sizeName(d))
                    .onAdjust(dir -> {
                        int s = d.size() + dir;
                        if (s < ShipDesign.SMALL || s > ShipDesign.HUGE) { g.misClick(); return; }
                        d.size(s);
                        g.softClick();
                        repaint();
                    }));
                items.add(AccessItem.of(() -> "Engine: " + comp(d.engine(), d))
                    .onAdjust(dir -> {
                        step(lab.engines(), d.engine(), dir, d::engine);
                        // as in the design screen: a slower engine may invalidate the maneuver class
                        List<ShipManeuver> manv = lab.availableManeuversForDesign(d);
                        if (!manv.contains(d.maneuver()))
                            d.maneuver(manv.get(manv.size()-1));
                    }));
                items.add(AccessItem.of(() -> "Maneuver: " + comp(d.maneuver(), d))
                    .onAdjust(dir -> step(lab.availableManeuversForDesign(d), d.maneuver(), dir, d::maneuver)));
                items.add(AccessItem.of(() -> "Armor: " + comp(d.armor(), d))
                    .onAdjust(dir -> step(lab.armors(), d.armor(), dir, d::armor)));
                items.add(AccessItem.of(() -> "Shield: " + comp(d.shield(), d))
                    .onAdjust(dir -> step(lab.shields(), d.shield(), dir, d::shield)));
                items.add(AccessItem.of(() -> "Computer: " + comp(d.computer(), d))
                    .onAdjust(dir -> step(lab.computers(), d.computer(), dir, d::computer)));
                items.add(AccessItem.of(() -> "ECM: " + comp(d.ecm(), d))
                    .onAdjust(dir -> step(lab.ecms(), d.ecm(), dir, d::ecm)));
                for (int i=0;i<ShipDesign.maxWeapons();i++) {
                    final int b = i;
                    items.add(AccessItem.of(() -> "Weapon " + (b+1) + ": " + comp(d.weapon(b), d))
                        .onAdjust(dir -> {
                            step(lab.weapons(), d.weapon(b), dir, w -> d.weapon(b, w));
                            if (d.weapon(b).isNone())
                                d.wpnCount(b, 0);
                        })
                        .detail(() -> d.weapon(b).isNone() ? "No weapon in this bank." : Fmt.clean(d.weapon(b).desc())));
                    items.add(AccessItem.of(() -> "Weapon " + (b+1) + " count: " + d.wpnCount(b) + maxFit(d, b))
                        .enabledWhen(() -> !d.weapon(b).isNone())
                        .onAdjust(dir -> {
                            if (d.weapon(b).isNone()) { g.misClick(); return; }
                            d.wpnCount(b, Math.max(0, d.wpnCount(b) + dir));
                            g.softClick();
                            repaint();
                        })
                        .detail(() -> "Number of weapons in bank " + (b+1) + ". Left and Right arrows change it. "
                                + "Space left: " + Math.round(d.availableSpace())));
                }
                for (int i=0;i<ShipDesign.maxSpecials();i++) {
                    final int b = i;
                    items.add(AccessItem.of(() -> "Special " + (b+1) + ": " + comp(d.special(b), d))
                        .onAdjust(dir -> step(d.availableSpecialsForSlot(b), d.special(b), dir, sp -> d.special(b, sp)))
                        .detail(() -> d.special(b).isNone() ? "No special device in this slot." : Fmt.clean(d.special(b).desc())));
                }
                items.add(AccessItem.of("Clear design").onActivate(() -> {
                    lab.clearDesign(d);
                    repaint();
                    say("Design cleared. " + designStatus(d));
                }));
                items.add(AccessItem.of("Create design").onActivate(() -> {
                    if (!d.validConfiguration()) {
                        say("The components do not fit in the hull. Remove components or choose a bigger hull.");
                        return;
                    }
                    if (d.name() == null || d.name().isEmpty())
                        lab.nameDesign(d);
                    manager().startTextInput("Name of the new design", d.name(), text -> {
                        // same steps as the create dialog of the design screen
                        d.active(true);
                        d.setIconKey();
                        String name = text.trim();
                        if (!name.isEmpty())
                            d.name(name);
                        else if (d.name() == null)
                            d.name(g.text("SHIP_DESIGN_UNNAMED_DESIGN"));
                        d.clearEmptyWeapons();
                        refreshUI();
                        manager().closeAllMenus();
                        say("Design " + d.name() + " created. Colonies can now build it.");
                    }, () -> say("Cancelled."));
                }));
                return items;
            });
            manager().openMenu(m);
        }
    }

    // ------------------------------------------------------------------
    // history (graph shown from the races screen or at game end)
    // ------------------------------------------------------------------
    static final class HistoryScreen extends AccessScreen {
        @Override
        public String name() { return "History"; }
        @Override
        public String summary() {
            return "The history map is a picture of territory over time and has no text. "
                + GameStatusAccessibility.empiresSummary() + " Escape closes it.";
        }
    }
}
