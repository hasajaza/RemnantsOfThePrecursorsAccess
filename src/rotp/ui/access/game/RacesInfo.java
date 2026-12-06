/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import rotp.model.empires.DiplomaticTreaty;
import rotp.model.empires.Empire;
import rotp.model.empires.EmpireView;
import rotp.model.empires.ShipView;
import rotp.model.empires.SpyNetwork;
import rotp.model.incidents.DiplomaticIncident;
import rotp.model.ships.ShipDesign;
import rotp.model.tech.Tech;
import rotp.model.tech.TechCategory;
import rotp.model.tech.TechTree;
import rotp.ui.access.AccessItem;
import rotp.ui.access.AccessMenu;
import rotp.ui.access.AccessibilityManager;
import rotp.ui.access.Fmt;
import rotp.ui.races.RacesDiplomacyUI;
import static rotp.ui.access.game.G.g;

/**
 * What the Races screen tabs show: diplomacy (leader, attitude, trade, foreign
 * relations, incidents), intelligence (known technologies) and military (fleet
 * report and ship designs seen). Built from the same model calls as those tabs,
 * so it shows only what the player knows.
 */
public final class RacesInfo {
    private RacesInfo() { }

    static Empire pl() { return g.player(); }

    /** Leader, homeworld, character and treaty, as the diplomacy tab's top box. */
    public static String leader(Empire e) {
        List<String> p = new ArrayList<>();
        try {
            String title = g.text("TITLE_LEADERNAME", e.race().text("_nameTitle"), e.leader().name());
            p.add("Leader " + Fmt.clean(e.replaceTokens(title, "alien")));
        }
        catch (Throwable t) { p.add("Leader " + e.leader().name()); }
        String home = e.sv.name(e.capitalSysId());
        if (home != null && !home.isEmpty())
            p.add("Home world " + home);
        if (!e.isPlayer()) {
            p.add("Character " + Fmt.clean(g.text("LEADER_PERSONALITY_FORMAT", e.leader().personality(), e.leader().objective())));
            EmpireView v = pl().viewForEmpire(e);
            if (v != null) {
                DiplomaticTreaty t = v.embassy().treaty();
                String s = "Treaty: " + Fmt.clean(t.status(pl()));
                if (t.isAlliance()) {
                    try { s += ", alliance standing " + ((rotp.model.empires.TreatyAlliance) t).standing(pl()) + " of 5 stars"; }
                    catch (Throwable x) { }
                }
                p.add(s);
            }
        }
        return Fmt.sentences(p);
    }
    /** How the other empire feels about the player: the label of the game's relations meter. */
    public static String attitude(Empire e) {
        EmpireView v = pl().viewForEmpire(e);
        if (v == null)
            return "Attitude unknown";
        if (e.masksDiplomacy())
            return "Attitude toward you unknown: the " + e.raceName() + " hide their feelings";
        float relations = v.otherView().embassy().relations();
        String[] ids = RacesDiplomacyUI.relationIds;
        int i = (int) (((relations + 100) / 200.0f) / (1.0f / ids.length));
        i = Math.max(0, Math.min(ids.length - 1, i));
        return "Attitude toward you: " + Fmt.clean(g.text(ids[i]));
    }
    public static String trade(Empire e) {
        EmpireView v = pl().viewForEmpire(e);
        if (v == null)
            return "";
        if (v.embassy().finalWar())
            return "Trade impossible: final war";
        if (!v.inEconomicRange())
            return "Trade: out of ship range, no trade possible";
        return "Trade treaty " + v.trade().level() + " BC per year, current profit " + Math.round(v.trade().profit()) + " BC";
    }
    /** The other empire's treaties with the empires it knows, as the foreign relations box. */
    public static String foreignRelations(Empire e) {
        EmpireView v = pl().viewForEmpire(e);
        if (v == null || !v.inEconomicRange())
            return "Foreign relations unknown until you have diplomatic contact within ship range";
        List<String> p = new ArrayList<>();
        List<EmpireView> contacts = new ArrayList<>(e.contacts());
        Collections.sort(contacts, EmpireView.PLAYER_LIST_ORDER);
        for (EmpireView c : contacts) {
            if (c.inEconomicRange())
                p.add((c.empire() == pl() ? "you" : c.empire().raceName()) + ": " + Fmt.clean(c.embassy().treaty().status(pl())));
        }
        return p.isEmpty() ? "Foreign relations: none known" : "Foreign relations: " + Fmt.join(p, ", ");
    }
    /** One incident, as the incident list: year, title, effect on relations, description. */
    static String incident(DiplomaticIncident inc, Empire with) {
        String s = "Year " + inc.dateOccurred() + (with != null ? ", " + with.raceName() : "") + ": " + Fmt.clean(inc.title())
                + ", effect " + Fmt.num(inc.currentSeverity());
        String d = Fmt.clean(inc.description());
        return d.isEmpty() ? s : s + ". " + d;
    }
    /** The other empire's view of incidents with the player, newest first. */
    static List<DiplomaticIncident> incidents(Empire e) {
        List<DiplomaticIncident> r = new ArrayList<>();
        EmpireView v = pl().viewForEmpire(e);
        if (v == null)
            return r;
        for (DiplomaticIncident inc : v.otherView().embassy().allIncidents())
            if (inc.currentSeverity() != 0)
                r.add(inc);
        Collections.sort(r, DiplomaticIncident.DATE);
        return r;
    }
    /** The player's own actions that other empires remember, as the player's diplomacy tab. */
    static List<Object[]> playerIncidents() {
        List<Object[]> r = new ArrayList<>();
        for (EmpireView v : pl().contacts())
            for (DiplomaticIncident inc : v.otherView().embassy().allIncidents())
                if (inc.currentSeverity() != 0 && inc.triggeredByAction())
                    r.add(new Object[] { inc, v.empire() });
        r.sort((a, b) -> DiplomaticIncident.DATE.compare((DiplomaticIncident) a[0], (DiplomaticIncident) b[0]));
        return r;
    }
    static void openIncidents(String title, List<String> lines) {
        AccessMenu m = new AccessMenu(title, () -> {
            List<AccessItem> items = new ArrayList<>();
            if (lines.isEmpty())
                items.add(AccessItem.of("No incidents remembered"));
            for (String s : lines)
                items.add(AccessItem.of(s));
            return items;
        });
        AccessibilityManager.instance().openMenu(m);
    }
    public static AccessItem incidentsItem(Empire e) {
        return AccessItem.of(() -> "Diplomatic incidents, " + incidents(e).size())
            .onActivate(() -> {
                List<String> lines = new ArrayList<>();
                for (DiplomaticIncident inc : incidents(e))
                    lines.add(incident(inc, null));
                openIncidents("Incidents the " + e.raceName() + " remember", lines);
            })
            .detail(() -> "Events that change how the " + e.raceName() + " feel about you; a negative effect lowers relations. Enter lists them, newest first.");
    }
    public static AccessItem playerIncidentsItem() {
        return AccessItem.of(() -> "Your diplomatic incidents, " + playerIncidents().size())
            .onActivate(() -> {
                List<String> lines = new ArrayList<>();
                for (Object[] o : playerIncidents())
                    lines.add(incident((DiplomaticIncident) o[0], (Empire) o[1]));
                openIncidents("Your actions other empires remember", lines);
            })
            .detail(() -> "Your actions that other empires remember, with the effect on their relations. Enter lists them, newest first.");
    }

    // ------------------------------------------------------------------
    // intelligence
    // ------------------------------------------------------------------
    public static String reportAge(Empire e) {
        EmpireView v = pl().viewForEmpire(e);
        if (v == null)
            return "";
        int age = v.spies().reportAge();
        if (age < 0)
            return "No spy report yet";
        return age == 0 ? "Spy report is current" : "Spy report is " + Fmt.plural(age, "year") + " old";
    }
    /** Technologies of one category from the latest spy report, those the player lacks first, as the intelligence tab. */
    static String techCategory(Empire e, int cat) {
        Empire p = pl();
        TechTree tree = p.viewForEmpire(e).spies().tech();
        TechCategory c = tree.category(cat);
        List<String> traded = new ArrayList<>(p.tech().tradedTechs());
        List<String> mine = p.tech().category(cat).knownTechs();
        List<String> lack = new ArrayList<>();
        List<String> shared = new ArrayList<>();
        for (String id : new ArrayList<>(c.knownTechs())) {
            Tech t = g.tech(id);
            if (t == null || t.level() <= 0 || t.free)
                continue;
            if (!mine.contains(id) && !traded.contains(id))
                lack.add(id);
            else
                shared.add(id);
        }
        Collections.sort(lack, Tech.REVERSE_LEVEL);
        Collections.sort(shared, Tech.REVERSE_LEVEL);
        StringBuilder sb = new StringBuilder(ResearchAccessibility.categoryName(c) + ": ");
        if (lack.isEmpty() && shared.isEmpty())
            return sb.append("nothing known").toString();
        sb.append(lack.isEmpty() ? "none you lack" : lack.size() + " you lack: " + names(lack));
        if (!shared.isEmpty())
            sb.append(". ").append(shared.size()).append(" you also know: ").append(names(shared));
        return sb.toString();
    }
    static String names(List<String> ids) {
        List<String> n = new ArrayList<>();
        for (String id : ids)
            n.add(Fmt.clean(g.tech(id).name()));
        return Fmt.join(n, ", ");
    }
    public static AccessItem techItem(Empire e) {
        return AccessItem.of(() -> "Known technologies. " + reportAge(e))
            .onActivate(() -> {
                AccessMenu m = new AccessMenu(e.raceName() + " technologies known from spy reports", () -> {
                    List<AccessItem> items = new ArrayList<>();
                    items.add(AccessItem.of(() -> reportAge(e)));
                    for (int i=0;i<TechTree.NUM_CATEGORIES;i++) {
                        final int cat = i;
                        items.add(AccessItem.of(() -> techCategory(e, cat)));
                    }
                    return items;
                });
                AccessibilityManager.instance().openMenu(m);
            })
            .detail(() -> "Technologies your spies have seen, per category. Those you lack can be stolen or traded. Enter opens the list.");
    }

    // ------------------------------------------------------------------
    // military
    // ------------------------------------------------------------------
    public static String fleetReport(Empire e) {
        EmpireView v = pl().viewForEmpire(e);
        if (v == null)
            return "";
        SpyNetwork.FleetView fv = v.spies().fleetView();
        if (fv.noReport())
            return "Fleet report: none yet";
        int age = fv.reportAge();
        return "Fleet report: " + fv.small() + " small, " + fv.medium() + " medium, " + fv.large() + " large, " + fv.huge() + " huge ships"
                + (age == 0 ? ", current" : ", " + Fmt.plural(age, "year") + " old");
    }
    static String designLine(ShipView sv, Empire e) {
        ShipDesign d = sv.design();
        String status;
        if (!d.active())
            status = "no longer built";
        else {
            int age = g.galaxy().currentYear() - sv.lastViewDate();
            status = age < 1 ? "in service" : "last seen " + Fmt.plural(age, "year") + " ago";
        }
        return d.name() + ", " + ShipAccessibility.sizeName(d) + " hull, " + status;
    }
    public static AccessItem designsItem(Empire e) {
        return AccessItem.of(() -> {
                EmpireView v = pl().viewForEmpire(e);
                int n = v == null || v.spies().ships() == null ? 0 : v.spies().ships().size();
                return "Ship designs seen, " + n;
            })
            .onActivate(() -> {
                AccessMenu m = new AccessMenu(e.raceName() + " ship designs", () -> {
                    List<AccessItem> items = new ArrayList<>();
                    items.add(AccessItem.of(() -> fleetReport(e)));
                    EmpireView v = pl().viewForEmpire(e);
                    List<ShipView> ships = v == null || v.spies().ships() == null ? new ArrayList<>() : new ArrayList<>(v.spies().ships());
                    Collections.sort(ships, ShipView.VIEW_ACTIVE);
                    if (ships.isEmpty())
                        items.add(AccessItem.of("No ship designs seen yet"));
                    for (ShipView sv : ships)
                        items.add(AccessItem.of(() -> designLine(sv, e))
                            .detail(() -> ShipAccessibility.alien(sv.design(), pl()))
                            .onActivate(() -> rotp.ui.access.speech.SpeechManager.instance().force(ShipAccessibility.alien(sv.design(), pl()))));
                    return items;
                });
                AccessibilityManager.instance().openMenu(m);
            })
            .detail(() -> fleetReport(e) + ". Enter lists the ship designs you have seen in combat or by scans; Enter or F8 on a design reads what is known of it.");
    }
}
