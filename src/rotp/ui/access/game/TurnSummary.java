/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.game;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import rotp.model.empires.Empire;
import rotp.model.empires.EmpireView;
import rotp.model.galaxy.ShipFleet;
import rotp.model.galaxy.StarSystem;
import rotp.model.tech.Tech;
import rotp.model.tech.TechTree;
import rotp.ui.access.Fmt;
import static rotp.ui.access.game.G.g;

/**
 * Snapshot of the player's empire taken before a turn is processed. After
 * the turn, {@link #describe(TurnSummary)} compares the new state with the
 * snapshot and produces the spoken turn summary.
 */
public final class TurnSummary {
    int year;
    float reserve;
    float population;
    Set<Integer> colonies = new HashSet<>();
    Set<String> knownTechs = new HashSet<>();
    Map<Integer, String> treaties = new HashMap<>();
    Set<Integer> contacts = new HashSet<>();
    int ships;
    Set<Integer> scouted = new HashSet<>();
    Set<Integer> threatened = new HashSet<>();

    private TurnSummary() { }

    public static TurnSummary snapshot() {
        if (!GameStatusAccessibility.gameRunning())
            return null;
        TurnSummary t = new TurnSummary();
        Empire p = g.player();
        t.year = g.galaxy().currentYear();
        t.reserve = p.totalReserve();
        t.population = p.totalPlanetaryPopulation();
        for (StarSystem s : p.allColonizedSystems())
            t.colonies.add(s.id);
        TechTree tree = p.tech();
        for (int i=0;i<TechTree.NUM_CATEGORIES;i++)
            t.knownTechs.addAll(tree.category(i).knownTechs());
        for (Empire e : g.galaxy().activeEmpires()) {
            if (e == p)
                continue;
            EmpireView v = p.viewForEmpire(e);
            if (v != null)
                t.treaties.put(e.id, v.embassy().treatyStatus());
            if (p.hasContacted(e.id))
                t.contacts.add(e.id);
        }
        for (ShipFleet fl : p.allFleets())
            t.ships += fl.numShips();
        for (int i=0;i<g.galaxy().numStarSystems();i++)
            if (p.sv.isScouted(i))
                t.scouted.add(i);
        try {
            for (StarSystem s : p.orderedUnderAttackSystems(true, true))
                t.threatened.add(s.id);
        }
        catch (Throwable ex) { }
        return t;
    }

    public static String describe(TurnSummary before) {
        if (!GameStatusAccessibility.gameRunning())
            return "";
        Empire p = g.player();
        List<String> parts = new ArrayList<>();
        parts.add("Turn " + g.galaxy().currentTurn() + ", year " + g.galaxy().currentYear());
        if (before == null) {
            parts.add(GameStatusAccessibility.alerts());
            return Fmt.sentences(parts);
        }
        // colonies
        List<String> gained = new ArrayList<>();
        Set<Integer> now = new HashSet<>();
        for (StarSystem s : p.allColonizedSystems()) {
            now.add(s.id);
            if (!before.colonies.contains(s.id))
                gained.add(StarSystemAccessibility.name(s));
        }
        if (!gained.isEmpty())
            parts.add("New colonies: " + Fmt.join(gained, ", "));
        List<String> lost = new ArrayList<>();
        for (Integer id : before.colonies)
            if (!now.contains(id))
                lost.add(StarSystemAccessibility.name(g.galaxy().system(id)));
        if (!lost.isEmpty())
            parts.add("Colonies lost: " + Fmt.join(lost, ", "));
        // research
        List<String> learned = new ArrayList<>();
        TechTree tree = p.tech();
        for (int i=0;i<TechTree.NUM_CATEGORIES;i++) {
            for (String id : tree.category(i).knownTechs()) {
                if (!before.knownTechs.contains(id)) {
                    Tech t = g.tech(id);
                    learned.add(t == null ? id : t.name());
                }
            }
        }
        if (!learned.isEmpty())
            parts.add("Technologies acquired: " + Fmt.join(learned, ", "));
        // economy
        float pop = p.totalPlanetaryPopulation();
        float dPop = pop - before.population;
        parts.add("Population " + Fmt.integer(pop) + (Math.round(dPop) != 0 ? ", " + signed(dPop) : ""));
        float dRes = p.totalReserve() - before.reserve;
        parts.add("Treasury " + Fmt.bc(p.totalReserve()) + (Math.round(dRes) != 0 ? ", " + signed(dRes) : ""));
        int ships = 0;
        for (ShipFleet fl : p.allFleets())
            ships += fl.numShips();
        if (ships != before.ships)
            parts.add("Ships " + ships + ", " + signed(ships - before.ships));
        // diplomacy
        for (Empire e : g.galaxy().activeEmpires()) {
            if (e == p)
                continue;
            if (p.hasContacted(e.id) && !before.contacts.contains(e.id))
                parts.add("First contact with the " + e.raceName());
            EmpireView v = p.viewForEmpire(e);
            if (v == null)
                continue;
            String st = v.embassy().treatyStatus();
            String old = before.treaties.get(e.id);
            if (old != null && st != null && !st.equals(old))
                parts.add("Relations with the " + e.raceName() + " changed to " + Fmt.clean(st));
        }
        // exploration
        int newScouted = 0;
        for (int i=0;i<g.galaxy().numStarSystems();i++)
            if (p.sv.isScouted(i) && !before.scouted.contains(i))
                newScouted++;
        if (newScouted > 0)
            parts.add(Fmt.plural(newScouted, "system") + " explored");
        // threats
        try {
            List<String> threats = new ArrayList<>();
            for (StarSystem s : p.orderedUnderAttackSystems(true, true))
                if (!before.threatened.contains(s.id))
                    threats.add(StarSystemAccessibility.name(s));
            if (!threats.isEmpty())
                parts.add("New threats at " + Fmt.join(threats, ", "));
        }
        catch (Throwable ex) { }
        for (StarSystem s : p.allColonizedSystems())
            if (s.colony() != null && s.colony().inRebellion())
                parts.add("Rebellion at " + StarSystemAccessibility.name(s));
        return Fmt.sentences(parts);
    }
    private static String signed(float f) {
        int i = Math.round(f);
        return (i >= 0 ? "up " : "down ") + Math.abs(i);
    }
}
