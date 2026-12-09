/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.game;

import java.util.ArrayList;
import java.util.List;
import rotp.model.colony.Colony;
import rotp.model.empires.Empire;
import rotp.model.empires.SystemInfo;
import rotp.model.galaxy.ShipFleet;
import rotp.model.galaxy.StarSystem;
import rotp.model.planet.Planet;
import rotp.model.planet.PlanetType;
import rotp.ui.access.Fmt;
import static rotp.ui.access.game.G.g;

/**
 * Text descriptions of star systems. Everything is read from the player's
 * own knowledge (player().sv), exactly what the sighted player sees in the
 * system panels; nothing is invented and unexplored systems reveal nothing
 * but their star.
 */
public final class StarSystemAccessibility {
    private StarSystemAccessibility() { }

    public enum Category {
        MINE("your colony"), ALLIED("allied"), AT_WAR("at war"), PACT("non-aggression pact"),
        NEUTRAL("neutral"), UNCOLONIZED("uncolonized"), NO_PLANET("no habitable planet"),
        ABANDONED("abandoned"), UNEXPLORED("unexplored");
        public final String spoken;
        Category(String s) { spoken = s; }
    }

    static Empire pl() { return g.player(); }
    static SystemInfo sv() { return pl().sv; }

    public static String name(StarSystem s) {
        String n = sv().name(s.id);
        return n == null || n.isEmpty() ? "unnamed system" : n;
    }
    /** The name, or for a system without one (not yet explored) "unnamed system at" its coordinates, so that unnamed systems can be told apart. */
    public static String label(StarSystem s) {
        String n = sv().name(s.id);
        return n == null || n.isEmpty() ? "unnamed system at " + coordinates(s) : n;
    }
    public static boolean scouted(StarSystem s) { return sv().isScouted(s.id); }

    public static Category category(StarSystem s) {
        Empire p = pl();
        int id = s.id;
        if (sv().isColonized(id)) {
            int emp = sv().empId(id);
            if (emp == p.id)
                return Category.MINE;
            if (p.alliedWith(emp))
                return Category.ALLIED;
            if (p.atWarWith(emp))
                return Category.AT_WAR;
            if (p.pactWith(emp))
                return Category.PACT;
            return Category.NEUTRAL;
        }
        if (!sv().isScouted(id))
            return Category.UNEXPLORED;
        if (s.planet().isEnvironmentNone())
            return Category.NO_PLANET;
        if (sv().isAbandoned(id))
            return Category.ABANDONED;
        return Category.UNCOLONIZED;
    }
    /** Owner text such as "Human homeworld" or "your colony". */
    public static String ownership(StarSystem s) {
        Category c = category(s);
        int id = s.id;
        switch (c) {
            case MINE: {
                Empire p = pl();
                if (p.isCapital(s))
                    return "your capital";
                if (p.isHomeworld(s))
                    return "your homeworld";
                return "your colony";
            }
            case ALLIED:
            case AT_WAR:
            case PACT:
            case NEUTRAL: {
                String d = Fmt.clean(sv().descriptiveName(id));
                return d + ", " + c.spoken;
            }
            default:
                return c.spoken;
        }
    }
    public static boolean isColonizationTarget(StarSystem s) {
        int id = s.id;
        if (!sv().isScouted(id) || sv().isColonized(id))
            return false;
        PlanetType pt = s.planet().type();
        if (pt == null || pt.isAsteroids() || s.planet().isEnvironmentNone())
            return false;
        return pl().canColonize(pt) && sv().inShipRange(id);
    }
    public static String planetType(StarSystem s) {
        if (!scouted(s))
            return "";
        PlanetType pt = s.planet().type();
        if (pt == null || pt.isAsteroids())
            return "no planet";
        return g.text(pt.key());
    }
    /** How colonizable the planet type is for the player (mirrors the colour code of the system panel). */
    public static String colonizability(StarSystem s) {
        if (!scouted(s))
            return "";
        PlanetType pt = s.planet().type();
        if (pt == null || pt.isAsteroids())
            return "";
        Empire p = pl();
        if (p.canColonize(pt))
            return "colonizable";
        if (p.isLearningToColonize(pt))
            return "colonizable once current research completes";
        if (p.canLearnToColonize(pt))
            return "needs technology to colonize";
        return "cannot be colonized";
    }
    public static String environment(StarSystem s) {
        if (!scouted(s))
            return "";
        Empire p = pl();
        if (p.isEnvironmentHostile(s))
            return g.text("PLANET_HOSTILE");
        if (p.isEnvironmentFertile(s))
            return g.text("PLANET_FERTILE");
        if (p.isEnvironmentGaia(s))
            return g.text("PLANET_GAIA");
        return "";
    }
    public static String resources(StarSystem s) {
        int id = s.id;
        if (sv().isArtifact(id)) return g.text("PLANET_ARTIFACTS");
        if (sv().isUltraPoor(id)) return g.text("PLANET_ULTRA_POOR");
        if (sv().isPoor(id))      return g.text("PLANET_POOR");
        if (sv().isUltraRich(id)) return g.text("PLANET_ULTRA_RICH");
        if (sv().isRich(id))      return g.text("PLANET_RICH");
        return "";
    }
    /** Planet size (and population if colonized), as the system panel shows it. */
    public static String sizeAndPopulation(StarSystem s) {
        if (!scouted(s))
            return "";
        Planet planet = s.planet();
        if (planet.maxSize() <= 0)
            return "";
        int id = s.id;
        int size = sv().currentSize(id);
        if (sv().isColonized(id)) {
            Colony c = sv().colony(id);
            if (c != null && c.inRebellion())
                return "in rebellion, size " + size;
            if (sv().empId(id) == pl().id)
                return "population " + Math.round(c.population()) + " of " + Math.round(planet.currentSize())
                        + ", size " + Math.round(planet.currentSize());
            if (sv().isSpied(id))
                return "population " + sv().population(id) + ", size " + size;
            return "size " + size;
        }
        return "size " + size;
    }
    public static String range(StarSystem s) {
        int id = s.id;
        if (sv().empId(id) == pl().id)
            return "";
        float d = (float) Math.ceil(sv().distance(id) * 10) / 10;
        String r;
        if (sv().inShipRange(id))
            r = "in ship range";
        else if (sv().inScoutRange(id))
            r = "in scout range only";
        else
            r = "out of range";
        return Fmt.ly(d) + " from nearest colony, " + r;
    }
    public static String coordinates(StarSystem s) {
        return Fmt.coords(s.x(), s.y());
    }
    public static String event(StarSystem s) {
        if (scouted(s) && s.hasEvent())
            return Fmt.clean(g.text(s.eventKey()));
        return "";
    }
    public static String star(StarSystem s) {
        try {
            String d = Fmt.clean(g.text(s.starType().description()));
            return s.inNebula() ? d + " Inside a nebula." : d;
        }
        catch (Throwable t) {
            return "";
        }
    }
    /** Fleets the player knows are at the system. */
    public static String fleetsHere(StarSystem s) {
        List<String> parts = new ArrayList<>();
        Empire p = pl();
        ShipFleet mine = s.orbitingFleetForEmpire(p);
        if (mine != null && !mine.isEmpty())
            parts.add("your fleet of " + Fmt.plural(mine.numShips(), "ship") + " in orbit");
        List<ShipFleet> known = sv().orbitingFleets(s.id);
        if (known != null) {
            for (ShipFleet fl : known) {
                if (fl == null || fl.empire() == p || !fl.visibleTo(p))
                    continue;
                parts.add(FleetAccessibility.ownerName(fl) + " fleet of "
                        + Fmt.plural(FleetAccessibility.visibleCount(fl), "ship"));
            }
        }
        return Fmt.join(parts, ", ");
    }
    /** One line for lists. */
    public static String shortLine(StarSystem s, boolean withCoords) {
        List<String> parts = new ArrayList<>();
        String label = label(s);
        parts.add(label);
        parts.add(ownership(s));
        if (scouted(s)) {
            parts.add(planetType(s));
            if (category(s) != Category.NO_PLANET)
                parts.add(sizeAndPopulation(s));
            parts.add(environment(s));
            parts.add(resources(s));
        }
        if (isColonizationTarget(s) && category(s) != Category.MINE)
            parts.add("colonization target");
        String f = fleetsHere(s);
        if (!f.isEmpty())
            parts.add(f);
        if (sv().empId(s.id) != pl().id) {
            float d = (float) Math.ceil(sv().distance(s.id) * 10) / 10;
            parts.add(Fmt.num(d) + " light years");
        }
        if (withCoords && label.equals(name(s))) // an unnamed system's label already has them
            parts.add(coordinates(s));
        return Fmt.join(parts, ", ");
    }
    /** Full description for the details key. */
    /**
     * Resources, artifacts and environment with their effects, as the game's
     * scouting and colonize prompts show them (MapOverlayColonizePrompt).
     */
    public static List<String> effects(StarSystem s) {
        List<String> p = new ArrayList<>();
        if (!scouted(s))
            return p;
        int id = s.id;
        Empire pl = pl();
        if (sv().isUltraPoor(id)) p.add(g.text("MAIN_SCOUT_ULTRA_POOR_DESC"));
        else if (sv().isPoor(id)) p.add(g.text("MAIN_SCOUT_POOR_DESC"));
        else if (sv().isRich(id)) p.add(g.text("MAIN_SCOUT_RICH_DESC"));
        else if (sv().isUltraRich(id)) p.add(g.text("MAIN_SCOUT_ULTRA_RICH_DESC"));
        if (sv().isOrionArtifact(id)) p.add(g.text("MAIN_SCOUT_ANCIENTS_DESC"));
        else if (sv().isArtifact(id)) p.add(g.text("MAIN_SCOUT_ARTIFACTS_DESC"));
        if (pl.isEnvironmentHostile(s)) p.add(g.text("MAIN_SCOUT_HOSTILE_DESC"));
        else if (pl.isEnvironmentFertile(s)) p.add(g.text("MAIN_SCOUT_FERTILE_DESC"));
        else if (pl.isEnvironmentGaia(s)) p.add(g.text("MAIN_SCOUT_GAIA_DESC"));
        List<String> out = new ArrayList<>();
        for (String t : p)
            out.add(Fmt.clean(t));
        return out;
    }
    public static String full(StarSystem s) {
        List<String> parts = new ArrayList<>();
        int id = s.id;
        parts.add(name(s) + ", " + ownership(s));
        if (!scouted(s)) {
            parts.add("Not yet explored");
            parts.add(star(s));
        }
        else {
            String pt = planetType(s);
            String col = colonizability(s);
            parts.add(Fmt.capitalize(pt) + (col.isEmpty() ? "" : ", " + col));
            String sp = sizeAndPopulation(s);
            if (!sp.isEmpty())
                parts.add(Fmt.capitalize(sp));
            // the effects, in the words of the game's scouting report
            List<String> eff = effects(s);
            if (!eff.isEmpty())
                parts.addAll(eff);
            else {
                String env = environment(s);
                if (!env.isEmpty())
                    parts.add("Environment " + env);
                String res = resources(s);
                if (!res.isEmpty())
                    parts.add("Resources " + res);
            }
            if (sv().isColonized(id) && sv().empId(id) != pl().id) {
                if (sv().isSpied(id)) {
                    parts.add("Factories " + sv().factories(id) + ", missile bases " + sv().bases(id)
                            + ", planetary shield " + sv().shieldLevel(id));
                    int age = sv().spyReportAge(id);
                    if (age > 0)
                        parts.add("Report is " + Fmt.plural(age, "year") + " old");
                }
                else
                    parts.add("No intelligence on population, factories or defences");
            }
            if (sv().isColonized(id) && sv().empId(id) == pl().id)
                parts.add(PlanetAccessibility.colonyOverview(s));
            String ev = event(s);
            if (!ev.isEmpty())
                parts.add("Event: " + ev);
            if (sv().hasStargate(id))
                parts.add("Has a stargate");
            String desc = "";
            try {
                PlanetType t = s.planet().type();
                if (t != null)
                    desc = Fmt.clean(g.text(t.description(pl())));
            }
            catch (Throwable t) { }
            if (!desc.isEmpty() && !desc.equals(pt))
                parts.add(desc);
        }
        String f = fleetsHere(s);
        if (!f.isEmpty())
            parts.add(Fmt.capitalize(f));
        String r = range(s);
        if (!r.isEmpty())
            parts.add(Fmt.capitalize(r));
        parts.add("Coordinates " + coordinates(s));
        String notes = s.notes();
        if (notes != null && !notes.isEmpty())
            parts.add("Notes: " + notes);
        return Fmt.sentences(parts);
    }
    /** Nearest known systems to a location, used to describe neighbourhoods. */
    public static String relativeTo(StarSystem from, StarSystem to) {
        float d = from.distanceTo(to);
        return Fmt.ly((float) Math.ceil(d * 10) / 10) + " " + Fmt.direction(from.x(), from.y(), to.x(), to.y());
    }
}
