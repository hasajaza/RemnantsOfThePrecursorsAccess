/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.game;

import java.util.ArrayList;
import java.util.List;
import rotp.model.empires.Empire;
import rotp.model.galaxy.ShipFleet;
import rotp.model.galaxy.StarSystem;
import rotp.model.ships.ShipDesign;
import rotp.ui.access.AccessItem;
import rotp.ui.access.AccessMenu;
import rotp.ui.access.AccessibilityManager;
import rotp.ui.access.Fmt;
import rotp.ui.access.speech.SpeechManager;
import rotp.ui.sprites.FlightPathSprite;
import static rotp.ui.access.game.G.g;

/**
 * Fleet orders: choose how many ships of each design to send, pick a
 * destination among the systems the fleet can reach, confirm. Orders are
 * carried out with the same model calls the fleet panel uses
 * (Ships.deploySubfleet, Ships.redirectFleet, Ships.undeployFleet).
 */
public final class FleetActions {
    private FleetActions() { }

    static AccessibilityManager manager() { return AccessibilityManager.instance(); }
    static void say(String s) { SpeechManager.instance().say(s); }
    static Empire pl() { return g.player(); }

    /** Ships chosen to be sent, per design id. */
    static final class Selection {
        final ShipFleet fleet;
        final int[] counts;
        Selection(ShipFleet fl) {
            fleet = fl;
            counts = new int[fl.num.length];
            for (int i=0;i<counts.length;i++)
                counts[i] = fl.num(i);
        }
        int total() {
            int n = 0;
            for (int c : counts)
                n += c;
            return n;
        }
        /** Temporary fleet with the selected ships, used for range and travel time like the fleet panel. */
        ShipFleet subfleet() {
            if (fleet.isInTransit() || fleet.isDeployed())
                return fleet;
            ShipFleet f = ShipFleet.copy(fleet);
            for (int i=0;i<counts.length;i++)
                f.num(i, counts[i]);
            return f;
        }
        boolean all() {
            for (int i=0;i<counts.length;i++)
                if (counts[i] != fleet.num(i))
                    return false;
            return true;
        }
    }

    public static void openFleetMenu(GalaxyMapAccessibility map, ShipFleet fl) {
        if (map != null)
            map.selectOnMap(fl);
        final Selection sel = new Selection(fl);
        AccessMenu m = new AccessMenu("Fleet orders", () -> {
            List<AccessItem> items = new ArrayList<>();
            items.add(AccessItem.of(() -> FleetAccessibility.brief(fl)).detail(() -> FleetAccessibility.full(fl)));
            if (!fl.isActive())
                return items;
            boolean adjustable = fl.canBeAdjustedBy(pl());
            for (int i=0;i<fl.num.length;i++) {
                if (fl.num(i) <= 0)
                    continue;
                final int d = i;
                ShipDesign design = pl().shipLab().design(d);
                if (adjustable)
                    items.add(AccessItem.of(() -> "Send " + sel.counts[d] + " of " + fl.num(d) + " " + design.name())
                        .onAdjust(dir -> {
                            sel.counts[d] = Math.max(0, Math.min(fl.num(d), sel.counts[d] + dir));
                        })
                        .detail(() -> ShipAccessibility.full(design) + " Left and Right arrows change how many ships of this design are sent."));
                else
                    items.add(AccessItem.of(() -> fl.num(d) + " " + design.name()).detail(() -> ShipAccessibility.full(design)));
            }
            if (fl.canBeSentBy(pl()))
                items.add(AccessItem.of(() -> (fl.isInTransit() ? "Redirect fleet" : "Choose destination") + ", " + Fmt.plural(sel.total(), "ship") + " selected")
                    .onActivate(() -> openDestinations(map, sel)));
            if (fl.isDeployed())
                items.add(AccessItem.of("Cancel departure, stay in orbit").onActivate(() -> {
                    g.galaxy().ships.undeployFleet(fl);
                    FlightPathSprite.clearWorkingPaths();
                    PlanetAccessibility.repaintMap();
                    manager().closeAllMenus();
                    say("Departure cancelled.");
                }));
            if (fl.isInTransit() || fl.isDeployed()) {
                items.add(AccessItem.of(() -> "Retreat on arrival: " + (fl.retreatOnArrival() ? "on" : "off"))
                    .enabledWhen(fl::isInTransit)
                    .onToggle(fl::toggleRetreatOnArrival)
                    .onActivate(() -> { fl.toggleRetreatOnArrival(); say(fl.retreatOnArrival() ? "Retreat on arrival on." : "Retreat on arrival off."); }));
                items.add(AccessItem.of(() -> "Rally, keep following the rally point: " + (fl.isRallied() ? "on" : "off"))
                    .onToggle(fl::toggleRally)
                    .onActivate(() -> { fl.toggleRally(); say(fl.isRallied() ? "Rally on." : "Rally off."); }));
            }
            return items;
        });
        manager().openMenu(m);
    }

    /** Systems the selected ships can be sent to, nearest first. */
    static List<StarSystem> destinations(Selection sel) {
        List<StarSystem> r = new ArrayList<>();
        ShipFleet sub = sel.subfleet();
        for (StarSystem s : GalaxyMapAccessibility.allSystems()) {
            if (sel.fleet.canSendTo(s.id) && sub.canReach(s))
                r.add(s);
        }
        r.sort((a, b) -> Float.compare(sub.travelTime(a), sub.travelTime(b)));
        return r;
    }
    static void openDestinations(GalaxyMapAccessibility map, Selection sel) {
        if (sel.total() == 0) {
            say("No ships selected. Use Left and Right arrows on a ship type to choose ships.");
            return;
        }
        List<StarSystem> dests = destinations(sel);
        if (dests.isEmpty()) {
            say("No system in range.");
            return;
        }
        ShipFleet sub = sel.subfleet();
        AccessMenu m = new AccessMenu("Destinations in range, nearest first", () -> {
            List<AccessItem> items = new ArrayList<>();
            for (StarSystem s : dests) {
                // Unexplored systems have no name: label() gives their coordinates.
                // The direction is seen from the fleet's position.
                items.add(AccessItem.of(() -> StarSystemAccessibility.label(s) + ", " + StarSystemAccessibility.ownership(s)
                        + (StarSystemAccessibility.isColonizationTarget(s) ? ", colonization target" : "")
                        + ", " + Fmt.turns(sub.travelTurns(s))
                        + ", " + Fmt.direction(sel.fleet.x(), sel.fleet.y(), s.x(), s.y()))
                    .detail(() -> StarSystemAccessibility.full(s))
                    .onActivate(() -> confirmSend(map, sel, s)));
            }
            return items;
        });
        manager().openMenu(m);
    }
    static void confirmSend(GalaxyMapAccessibility map, Selection sel, StarSystem dest) {
        ShipFleet sub = sel.subfleet();
        int turns = sub.travelTurns(dest);
        String q = "Send " + Fmt.plural(sel.total(), "ship") + " to " + StarSystemAccessibility.label(dest)
                + ", arriving in " + Fmt.turns(turns) + "?";
        confirm(q, () -> {
            ShipFleet fl = sel.fleet;
            boolean ok = true;
            if (fl.isInTransit())
                g.galaxy().ships.redirectFleet(fl, dest.id);
            else if (sel.total() > 0)
                g.galaxy().ships.deploySubfleet(fl, sel.counts, dest.id);
            else
                ok = false;
            FlightPathSprite.clearWorkingPaths();
            PlanetAccessibility.repaintMap();
            manager().closeAllMenus();
            if (ok)
                say("Fleet ordered to " + StarSystemAccessibility.label(dest) + ", arriving in " + Fmt.turns(turns) + ". It leaves when the turn ends.");
            else
                say("The order could not be given.");
        });
    }
    /** Yes/No confirmation as a two-item menu; Escape also cancels. */
    public static void confirm(String question, Runnable yes) {
        AccessMenu m = new AccessMenu(question, () -> {
            List<AccessItem> items = new ArrayList<>();
            items.add(AccessItem.of("Yes, confirm").onActivate(yes));
            items.add(AccessItem.of("No, cancel").onActivate(() -> say("Cancelled.")));
            return items;
        }).closeOnActivate(true);
        manager().openMenu(m);
    }

    /** List of the player's fleets that can be sent to a system. */
    public static void openFleetsToSystem(GalaxyMapAccessibility map, StarSystem dest) {
        List<ShipFleet> fleets = new ArrayList<>();
        for (ShipFleet fl : pl().orderedFleets()) {
            if (fl.canBeSentBy(pl()) && fl.canSendTo(dest.id) && fl.canReach(dest))
                fleets.add(fl);
        }
        if (fleets.isEmpty()) {
            say("None of your fleets can reach " + StarSystemAccessibility.name(dest) + ".");
            return;
        }
        fleets.sort((a, b) -> Float.compare(a.travelTime(dest), b.travelTime(dest)));
        AccessMenu m = new AccessMenu("Fleets that can reach " + StarSystemAccessibility.name(dest), () -> {
            List<AccessItem> items = new ArrayList<>();
            for (ShipFleet fl : fleets)
                items.add(AccessItem.of(() -> FleetAccessibility.brief(fl) + ", " + Fmt.turns(fl.travelTurns(dest)) + " away")
                    .detail(() -> FleetAccessibility.full(fl))
                    .onActivate(() -> confirmSend(map, new Selection(fl), dest)));
            return items;
        });
        manager().openMenu(m);
    }
}
