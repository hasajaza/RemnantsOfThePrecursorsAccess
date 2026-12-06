/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.game;

import java.util.ArrayList;
import java.util.List;
import rotp.model.empires.Empire;
import rotp.model.empires.EmpireView;
import rotp.model.galaxy.ShipFleet;
import rotp.model.galaxy.StarSystem;
import rotp.model.tech.TechCategory;
import rotp.model.tech.TechTree;
import rotp.ui.access.Fmt;
import static rotp.ui.access.game.G.g;

/** Empire status (F5) and the empire-wide summaries of the galaxy map. */
public final class GameStatusAccessibility {
    private GameStatusAccessibility() { }

    public static boolean gameRunning() {
        try {
            return g.galaxy() != null && g.player() != null;
        }
        catch (Throwable t) {
            return false;
        }
    }
    public static String describe() {
        if (!gameRunning())
            return "No game in progress.";
        Empire p = g.player();
        List<String> parts = new ArrayList<>();
        parts.add("Year " + g.galaxy().currentYear() + ", turn " + g.galaxy().currentTurn());
        parts.add(p.raceName() + " empire, " + Fmt.plural(p.numColonies(), "colony", "colonies"));
        parts.add("Population " + Fmt.integer(p.totalPlanetaryPopulation()) + ", production "
                + Fmt.integer(p.totalPlanetaryProduction()) + " BC");
        parts.add("Treasury " + Fmt.bc(p.totalReserve()));
        try {
            parts.add("Research " + Fmt.integer(p.totalPlanetaryResearch()) + " points per turn");
        }
        catch (Throwable t) { }
        parts.add(Fmt.plural(p.allFleets().size(), "fleet"));
        List<Empire> wars = p.warEnemies();
        if (wars.isEmpty())
            parts.add("At peace");
        else {
            List<String> n = new ArrayList<>();
            for (Empire e : wars)
                n.add(e.raceName());
            parts.add("At war with " + Fmt.join(n, ", "));
        }
        if (g.session().performingTurn())
            parts.add("Turn in progress");
        parts.add(alerts());
        return Fmt.sentences(parts);
    }
    /** Systems with alerts: under attack, events, rebellions. */
    public static String alerts() {
        if (!gameRunning())
            return "";
        Empire p = g.player();
        List<String> parts = new ArrayList<>();
        try {
            List<StarSystem> attacked = p.orderedUnderAttackSystems(true, true);
            if (!attacked.isEmpty()) {
                List<String> n = new ArrayList<>();
                for (StarSystem s : attacked)
                    n.add(StarSystemAccessibility.name(s));
                parts.add("Threatened systems: " + Fmt.join(n, ", "));
            }
        }
        catch (Throwable t) { }
        List<String> rebels = new ArrayList<>();
        for (StarSystem s : p.allColonizedSystems()) {
            if (s.colony() != null && s.colony().inRebellion())
                rebels.add(StarSystemAccessibility.name(s));
        }
        if (!rebels.isEmpty())
            parts.add("Rebellion at " + Fmt.join(rebels, ", "));
        return parts.isEmpty() ? "No alerts." : Fmt.sentences(parts);
    }
    public static String colonySummary() {
        if (!gameRunning())
            return "No game in progress.";
        Empire p = g.player();
        List<String> parts = new ArrayList<>();
        List<StarSystem> cols = p.orderedColonies();
        parts.add(Fmt.plural(cols.size(), "colony", "colonies"));
        for (StarSystem s : cols) {
            rotp.model.colony.Colony c = s.colony();
            if (c == null)
                continue;
            String line = StarSystemAccessibility.name(s) + ": population " + Fmt.integer(c.population())
                    + ", factories " + Math.round(c.industry().factories())
                    + ", production " + Fmt.integer(c.production())
                    + (c.allocation(rotp.model.colony.Colony.SHIP) > 0 ? ", building " + PlanetAccessibility.designName(c) : ", no ship building");
            if (c.inRebellion())
                line += ", in rebellion";
            parts.add(line);
        }
        return Fmt.sentences(parts);
    }
    public static String researchSummary() {
        if (!gameRunning())
            return "No game in progress.";
        TechTree t = g.player().tech();
        List<String> parts = new ArrayList<>();
        try {
            parts.add("Total research " + Fmt.integer(g.player().totalPlanetaryResearch()) + " points per turn");
        }
        catch (Throwable ex) { }
        for (int i=0;i<TechTree.NUM_CATEGORIES;i++) {
            TechCategory c = t.category(i);
            parts.add(ResearchAccessibility.categoryLine(c));
        }
        return Fmt.sentences(parts);
    }
    public static String fleetSummary() {
        if (!gameRunning())
            return "No game in progress.";
        Empire p = g.player();
        List<String> parts = new ArrayList<>();
        List<ShipFleet> mine = p.orderedFleets();
        parts.add(Fmt.plural(mine.size(), "fleet") + " of yours");
        for (ShipFleet fl : mine)
            parts.add(FleetAccessibility.brief(fl));
        // every other empire's fleet in scanner range, whatever the relation
        List<ShipFleet> aliens = new ArrayList<>();
        for (ShipFleet fl : p.orderedEnemyFleets())
            if (fl.isActive() && fl.visibleTo(p))
                aliens.add(fl);
        if (aliens.isEmpty())
            parts.add("No alien fleets in scanner range");
        else {
            parts.add(Fmt.plural(aliens.size(), "alien fleet") + " in scanner range");
            for (ShipFleet fl : aliens)
                parts.add(FleetAccessibility.brief(fl));
        }
        return Fmt.sentences(parts);
    }
    public static String empireLine(Empire e) {
        Empire p = g.player();
        List<String> parts = new ArrayList<>();
        parts.add(e.raceName() + (e.leader() != null ? ", led by " + e.leader().name() : ""));
        EmpireView v = p.viewForEmpire(e);
        if (v != null) {
            parts.add(Fmt.clean(v.embassy().treatyStatus()));
            try {
                // the game's relations meter: how they feel about the player
                parts.add(Fmt.lower(RacesInfo.attitude(e)));
            }
            catch (Throwable t) { }
            if (p.tradingWith(e))
                parts.add("trading");
        }
        if (!p.hasContacted(e.id))
            parts.add("no contact");
        return Fmt.join(parts, ", ");
    }
    public static String empiresSummary() {
        if (!gameRunning())
            return "No game in progress.";
        Empire p = g.player();
        List<String> parts = new ArrayList<>();
        List<Empire> known = new ArrayList<>();
        for (Empire e : g.galaxy().activeEmpires())
            if (e != p && p.knowsOf(e))
                known.add(e);
        parts.add(Fmt.plural(known.size(), "known empire") + " besides yours");
        for (Empire e : known)
            parts.add(empireLine(e));
        return Fmt.sentences(parts);
    }
}
