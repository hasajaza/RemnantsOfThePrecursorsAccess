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
import rotp.model.galaxy.Transport;
import rotp.model.ships.ShipDesign;
import rotp.ui.access.Fmt;
import static rotp.ui.access.game.G.g;

/** Text descriptions of fleets and troop transports, limited to what the player can see. */
public final class FleetAccessibility {
    private FleetAccessibility() { }

    static Empire pl() { return g.player(); }

    public static String ownerName(ShipFleet fl) {
        Empire e = fl.empire();
        if (e == null)
            return "unknown";
        if (e == pl())
            return "your";
        if (e.isPlayer() || pl().hasContacted(e.id))
            return e.raceName();
        return "unknown alien";
    }
    public static String relation(Empire e) {
        Empire p = pl();
        if (e == null)
            return "";
        if (e == p)
            return "";
        if (!p.hasContacted(e.id))
            return "no contact";
        if (p.alliedWith(e.id))
            return "allied";
        if (p.atWarWith(e.id))
            return "at war";
        if (p.pactWith(e.id))
            return "non-aggression pact";
        return "at peace";
    }
    public static int visibleCount(ShipFleet fl) {
        int[] v = fl.visibleShips(pl().id);
        int n = 0;
        for (int x : v)
            n += x;
        return n;
    }
    /** Ship stacks, such as "2 Scout, 1 Colony Ship". */
    public static String composition(ShipFleet fl) {
        Empire p = pl();
        int[] v = fl.visibleShips(p.id);
        boolean contact = fl.empire() == p || p.hasContacted(fl.empId());
        List<String> parts = new ArrayList<>();
        for (int i=0;i<v.length;i++) {
            if (v[i] <= 0)
                continue;
            ShipDesign d = fl.empire().shipLab().design(i);
            String name = d == null ? "unknown ship" : contact ? d.name() : ShipAccessibility.sizeName(d) + " ship";
            parts.add(v[i] + " " + name);
        }
        return parts.isEmpty() ? "no visible ships" : Fmt.join(parts, ", ");
    }
    public static String sysName(StarSystem s) {
        if (s == null)
            return "deep space";
        String n = pl().sv.name(s.id);
        return n == null || n.isEmpty() ? "an unnamed system at " + Fmt.coords(s.x(), s.y()) : n;
    }
    /** Where the fleet is and where it is going. */
    public static String location(ShipFleet fl) {
        Empire p = pl();
        if (fl.isInTransit()) {
            String s = "in transit";
            if (fl.hasDestination() && (fl.empire() == p || p.knowETA(fl))) {
                s += " to " + sysName(fl.destination());
                try {
                    s += ", arriving in " + Fmt.turns(Math.max(1, fl.travelTurnsRemaining()));
                }
                catch (Throwable t) { }
            }
            s += ", near " + Fmt.coords(fl.x(), fl.y());
            if (fl.retreatOnArrival())
                s += ", will retreat on arrival";
            return s;
        }
        if (fl.isDeployed()) {
            String s = "leaving " + sysName(fl.system());
            if (fl.hasDestination())
                s += " for " + sysName(fl.destination()) + ", " + Fmt.turns(fl.travelTurns(fl.destination()));
            return s;
        }
        return "orbiting " + sysName(fl.system());
    }
    public static String brief(ShipFleet fl) {
        List<String> p = new ArrayList<>();
        String owner = ownerName(fl);
        String rel = relation(fl.empire());
        p.add(owner.equals("your") ? "Your fleet" : owner + " fleet" + (rel.isEmpty() ? "" : ", " + rel));
        p.add(Fmt.plural(visibleCount(fl), "ship"));
        p.add(composition(fl));
        p.add(location(fl));
        if (fl.isRallied())
            p.add("rallying");
        return Fmt.join(p, ", ");
    }
    public static String full(ShipFleet fl) {
        List<String> p = new ArrayList<>();
        p.add(brief(fl));
        Empire pl = pl();
        if (fl.empire() == pl) {
            try {
                p.add("Range " + Fmt.ly(fl.range()));
                p.add("Slowest warp speed " + Fmt.num(fl.slowestStackSpeed()));
            }
            catch (Throwable t) { }
            p.add(fl.isArmed() ? "Armed" : "Unarmed");
        }
        else {
            try {
                p.add(fl.isPotentiallyArmed(pl) ? "Possibly armed" : "Unarmed");
            }
            catch (Throwable t) { }
        }
        int[] v = fl.visibleShips(pl.id);
        for (int i=0;i<v.length;i++) {
            if (v[i] <= 0)
                continue;
            ShipDesign d = fl.empire().shipLab().design(i);
            if (d == null)
                continue;
            p.add(v[i] + " of " + (fl.empire() == pl ? ShipAccessibility.brief(d) : ShipAccessibility.alien(d, pl)));
        }
        return Fmt.sentences(p);
    }
    public static String transport(Transport tr) {
        Empire p = pl();
        Empire e = tr.empire();
        boolean mine = e == p;
        boolean contact = mine || p.hasContacted(e.id);
        String owner = mine ? "Your" : contact ? e.raceName() : "Unknown alien";
        String s = owner + " troop transport";
        if (mine || contact)
            s += ", " + Fmt.plural(Math.max(0, tr.size()), "troop");
        if (tr.destination() != null && (mine || p.knowETA(tr)))
            s += ", heading to " + sysName(tr.destination());
        s += ", near " + Fmt.coords(tr.x(), tr.y());
        return s;
    }
}
