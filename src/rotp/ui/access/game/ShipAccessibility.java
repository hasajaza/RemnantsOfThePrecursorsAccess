/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.game;

import java.util.ArrayList;
import java.util.List;
import rotp.model.empires.Empire;
import rotp.model.empires.ShipView;
import rotp.model.ships.ShipDesign;
import rotp.model.ships.ShipSpecial;
import rotp.model.ships.ShipWeapon;
import rotp.ui.access.Fmt;
import static rotp.ui.access.game.G.g;

/** Text descriptions of ship designs. */
public final class ShipAccessibility {
    private ShipAccessibility() { }

    public static String sizeName(ShipDesign d) {
        try { return Fmt.clean(d.sizeDesc()); }
        catch (Throwable t) { return ""; }
    }
    public static String missionName(ShipDesign d) {
        switch (d.mission()) {
            case ShipDesign.COLONY:    return "colony ship";
            case ShipDesign.SCOUT:     return "scout";
            case ShipDesign.BOMBER:    return "bomber";
            case ShipDesign.FIGHTER:   return "fighter";
            case ShipDesign.DESTROYER: return "destroyer";
            default:                   return "";
        }
    }
    /** Weapons as "2 Laser, 1 Nuclear Missile". */
    public static String weapons(ShipDesign d) {
        List<String> w = new ArrayList<>();
        for (int i=0;i<ShipDesign.maxWeapons();i++) {
            ShipWeapon wpn = d.weapon(i);
            if (wpn != null && !wpn.noWeapon() && d.wpnCount(i) > 0)
                w.add(d.wpnCount(i) + " " + wpn.name());
        }
        return w.isEmpty() ? "unarmed" : Fmt.join(w, ", ");
    }
    public static String specials(ShipDesign d) {
        List<String> s = new ArrayList<>();
        for (int i=0;i<ShipDesign.maxSpecials();i++) {
            ShipSpecial sp = d.special(i);
            if (sp != null && !sp.isNone())
                s.add(sp.name());
        }
        return Fmt.join(s, ", ");
    }
    /** Short line for one of the player's own designs. */
    public static String brief(ShipDesign d) {
        List<String> p = new ArrayList<>();
        p.add(d.name());
        p.add(sizeName(d));
        String m = missionName(d);
        if (!m.isEmpty())
            p.add(m);
        p.add("cost " + d.cost() + " BC");
        p.add(weapons(d));
        return Fmt.join(p, ", ");
    }
    /** Full statistics of one of the player's own designs. */
    public static String full(ShipDesign d) {
        List<String> p = new ArrayList<>();
        p.add(d.name() + ", " + sizeName(d) + " hull" + (missionName(d).isEmpty() ? "" : ", " + missionName(d)));
        p.add("Cost " + d.cost() + " BC");
        p.add("Hit points " + Math.round(d.hullPoints()));
        add(p, "Armor", d.armor() == null ? "" : d.armor().name());
        add(p, "Shield", d.shield() == null || d.shield().isNone() ? "none" : d.shield().name());
        add(p, "Computer", d.computer() == null || d.computer().isNone() ? "none" : d.computer().name());
        add(p, "ECM", d.ecm() == null || d.ecm().isNone() ? "none" : d.ecm().name());
        add(p, "Engine", d.engine() == null ? "" : d.engine().name());
        try { p.add("Warp speed " + d.warpSpeed() + ", combat speed " + d.combatSpeed()); } catch (Throwable t) { }
        add(p, "Maneuver", d.maneuver() == null ? "" : d.maneuver().name());
        p.add("Weapons: " + weapons(d));
        String sp = specials(d);
        if (!sp.isEmpty())
            p.add("Specials: " + sp);
        int count = 0;
        try { count = g.player().shipDesignCount(d.id()); } catch (Throwable t) { }
        p.add(Fmt.plural(count, "ship") + " in service");
        if (d.obsolete())
            p.add("Obsolete");
        return Fmt.sentences(p);
    }
    private static void add(List<String> p, String label, String v) {
        if (v != null && !v.isEmpty())
            p.add(label + " " + v);
    }
    /** What the player knows about an alien design, from its ship view. */
    public static String alien(ShipDesign d, Empire viewer) {
        List<String> p = new ArrayList<>();
        Empire owner = d.empire();
        boolean contact = owner == viewer || viewer.hasContacted(owner.id);
        p.add((contact ? d.name() + ", " : "") + sizeName(d) + " hull");
        ShipView v = null;
        try { v = viewer.shipViewFor(d); } catch (Throwable t) { }
        if (v == null) {
            p.add("Not scanned, details unknown");
            return Fmt.sentences(p);
        }
        if (v.hitsKnown())    p.add("Hit points " + Math.round(d.hullPoints()));
        if (v.armorKnown() && d.armor() != null)       p.add("Armor " + d.armor().name());
        if (v.shieldKnown())  p.add("Shield " + (d.shield() == null || d.shield().isNone() ? "none" : d.shield().name()));
        if (v.computerKnown())p.add("Computer " + (d.computer() == null || d.computer().isNone() ? "none" : d.computer().name()));
        if (v.ecmKnown())     p.add("ECM " + (d.ecm() == null || d.ecm().isNone() ? "none" : d.ecm().name()));
        if (v.engineKnown() && d.engine() != null)     p.add("Engine " + d.engine().name());
        if (v.combatSpeedKnown()) p.add("Combat speed " + d.combatSpeed());
        List<String> w = new ArrayList<>();
        boolean unknownWeapons = false;
        for (int i=0;i<ShipDesign.maxWeapons();i++) {
            if (!v.hasWeapon(i))
                continue;
            if (v.weaponKnown(i))
                w.add(d.wpnCount(i) + " " + d.weapon(i).name());
            else
                unknownWeapons = true;
        }
        if (unknownWeapons)
            w.add("unidentified weapons");
        p.add("Weapons: " + (w.isEmpty() ? "none seen" : Fmt.join(w, ", ")));
        List<String> s = new ArrayList<>();
        for (int i=0;i<ShipDesign.maxSpecials();i++) {
            if (v.hasSpecial(i) && v.specialKnown(i))
                s.add(d.special(i).name());
        }
        if (!s.isEmpty())
            p.add("Specials: " + Fmt.join(s, ", "));
        return Fmt.sentences(p);
    }
}
