/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.game;

import java.util.ArrayList;
import java.util.List;
import rotp.model.colony.Colony;
import rotp.model.colony.ColonyShipyard;
import rotp.model.galaxy.StarSystem;
import rotp.model.ships.Design;
import rotp.ui.RotPUI;
import rotp.ui.access.AccessItem;
import rotp.ui.access.Fmt;
import rotp.ui.access.speech.SpeechManager;
import static rotp.ui.access.game.G.g;

/**
 * Planet and colony management for the player's own colonies: the
 * information of the colony panel and the same controls (spending
 * sliders, slider locks, ship design, build limit, missile base target).
 * Every control calls the method the original mouse handler calls.
 */
public final class PlanetAccessibility {
    private PlanetAccessibility() { }

    public static final String[] CATEGORY_NAMES = { "Ships", "Defense", "Industry", "Ecology", "Research" };

    public static String categoryName(int cat) {
        try {
            String s = Fmt.clean(g.text(Colony.categoryName(cat)));
            if (!s.isEmpty())
                return s;
        }
        catch (Throwable t) { }
        return CATEGORY_NAMES[cat];
    }
    public static String result(Colony c, int cat) {
        try { return Fmt.clean(g.text(c.category(cat).upcomingResult())); }
        catch (Throwable t) { return ""; }
    }
    public static String spending(Colony c, int cat) {
        StringBuilder sb = new StringBuilder();
        sb.append(categoryName(cat)).append(' ').append(Math.round(c.pct(cat) * 100)).append(" percent");
        if (c.locked(cat))
            sb.append(", locked");
        String r = result(c, cat);
        if (!r.isEmpty())
            sb.append(", ").append(r);
        if (cat == Colony.ECOLOGY) {
            try {
                int growth = c.ecology().upcomingPopGrowth();
                sb.append(", population growth ").append(growth >= 0 ? "plus " : "minus ").append(Math.abs(growth));
            }
            catch (Throwable t) { }
        }
        return sb.toString();
    }
    public static String designName(Colony c) {
        Design d = c.shipyard().design();
        return d == null ? "none" : d.name();
    }
    public static String buildLimit(Colony c) {
        try { return Fmt.clean(c.shipyard().buildLimitStr()); }
        catch (Throwable t) { return String.valueOf(c.shipyard().buildLimit()); }
    }
    /** What the ship yard does: the selected design is only built when ship spending is above 0. */
    public static String shipyardStatus(Colony c) {
        if (c.allocation(Colony.SHIP) == 0)
            return "Ship yard not building, ship spending 0 percent, selected design " + designName(c);
        String r = result(c, Colony.SHIP);
        return "Ship yard building " + designName(c) + (r.isEmpty() ? "" : ", " + r) + ", build limit " + buildLimit(c);
    }
    /**
     * Rebels at the colony. Enemy spies incite rebels; when they reach half the
     * population the colony rebels and produces nothing until troops from
     * another colony defeat them (Colony.inciteRebels, Colony.production).
     */
    public static String rebellionLine(Colony c) {
        int r = c.rebels();
        if (c.inRebellion())
            return "In rebellion, " + r + " million rebels, no production. Send troops from another colony to end it";
        if (r > 0)
            return r + " million rebels, the colony rebels if they reach half its population";
        return "";
    }
    /** Reserve tax this colony pays, as Colony.colonyTaxPct computes it. Empty when the empire tax is 0. */
    public static String colonyTaxLine(Colony c) {
        if (c.empire().empireTaxLevel() == 0)
            return "";
        if (c.embargoed())
            return "";
        float pct = c.colonyTaxPct();
        if (pct <= 0)
            return "Pays no reserve tax: not fully developed, and only developed colonies are taxed";
        return "Reserve tax " + Fmt.pct(pct) + " of production, " + Fmt.num(c.production() * pct) + " BC, half of it reaches the treasury";
    }
    /** Summary of one of the player's colonies. */
    public static String colonyOverview(StarSystem s) {
        Colony c = s.colony();
        if (c == null)
            return "";
        List<String> p = new ArrayList<>();
        String reb = rebellionLine(c);
        if (!reb.isEmpty())
            p.add(reb);
        if (c.quarantined())
            p.add("Quarantined");
        if (c.underSiege())
            p.add("Under siege");
        if (c.embargoed())
            p.add("Blockaded: pays no reserve tax and earns no trade income");
        p.add("Population " + Fmt.num(c.population()) + " of maximum " + Math.round(s.planet().currentSize()));
        try {
            p.add("Factories " + Math.round(c.industry().factories()) + " of " + c.industry().maxBuildableFactories());
        }
        catch (Throwable t) { }
        p.add("Production " + Fmt.integer(c.production()) + " BC, total income " + Fmt.integer(c.totalIncome()) + " BC");
        p.add("Missile bases " + c.defense().missileBases() + ", target " + c.defense().maxBases());
        p.add("Planetary shield " + c.defense().shieldLevel());
        p.add(shipyardStatus(c));
        String tax = colonyTaxLine(c);
        if (!tax.isEmpty())
            p.add(tax);
        if (c.hasStargate())
            p.add("Has stargate");
        int incoming = 0;
        try { incoming = c.incomingTransports(); } catch (Throwable t) { }
        if (incoming > 0)
            p.add(Fmt.plural(incoming, "incoming troop"));
        return Fmt.sentences(p);
    }
    public static String spendingSummary(Colony c) {
        List<String> p = new ArrayList<>();
        for (int i=0;i<5;i++)
            p.add(spending(c, i));
        return Fmt.sentences(p);
    }

    // ------------------------------------------------------------------
    // controls
    // ------------------------------------------------------------------
    /** Same as the arrow buttons of the spending sliders. */
    public static boolean adjustSpending(Colony c, int cat, int dir) {
        float prevTech = c.totalPlanetaryResearch();
        if (!c.canAdjust(cat)) {
            SpeechManager.instance().say(categoryName(cat) + (c.locked(cat) ? " is locked. Press Space to unlock." : " cannot be changed now."));
            return false;
        }
        boolean changed = c.increment(cat, dir);
        if (changed) {
            float techAdj = c.totalPlanetaryResearch() - prevTech;
            RotPUI.instance().techUI().adjustPlanetaryResearch(techAdj);
            g.softClick();
            repaintMap();
        }
        else {
            g.misClick();
        }
        return changed;
    }
    public static void toggleLock(Colony c, int cat) {
        c.toggleLock(cat);
        g.softClick();
        repaintMap();
    }
    public static boolean cycleDesign(Colony c, int dir) {
        ColonyShipyard y = c.shipyard();
        if (!y.canCycleDesign()) {
            g.misClick();
            SpeechManager.instance().say("No other ship design available.");
            return false;
        }
        if (dir > 0)
            y.goToNextDesign();
        else
            y.goToPrevDesign();
        g.softClick();
        repaintMap();
        return true;
    }
    public static boolean adjustBuildLimit(Colony c, int dir) {
        boolean ok = dir > 0 ? c.shipyard().incrementBuildLimit(1) : c.shipyard().decrementBuildLimit(1);
        if (ok) g.softClick(); else g.misClick();
        repaintMap();
        return ok;
    }
    public static boolean adjustMaxBases(Colony c, int dir) {
        boolean ok = dir > 0 ? c.defense().incrementMaxBases() : c.defense().decrementMaxBases();
        if (ok) g.softClick(); else g.misClick();
        repaintMap();
        return ok;
    }
    static void repaintMap() {
        try { RotPUI.instance().mainUI().repaint(); } catch (Throwable t) { }
    }

    /** Items for managing one colony, used by the galaxy map system menu and the colonies screen. */
    public static List<AccessItem> colonyItems(StarSystem s) {
        List<AccessItem> items = new ArrayList<>();
        Colony c = s.colony();
        if (c == null || c.empire() != g.player())
            return items;
        for (int i=0;i<5;i++) {
            final int cat = i;
            items.add(AccessItem.of(() -> spending(c, cat))
                .onAdjust(d -> adjustSpending(c, cat, d))
                .onToggle(() -> toggleLock(c, cat))
                .detail(() -> spending(c, cat) + ". Left and Right arrows change the share by one step, Space locks or unlocks the slider."));
        }
        items.add(AccessItem.of(() -> "Ship design: " + designName(c) + (c.shipyard().design() != null ? ", cost " + c.shipyard().design().cost() + " BC" : "")
                + (c.allocation(Colony.SHIP) == 0 ? ", not built while ship spending is 0 percent" : ""))
            .onAdjust(d -> cycleDesign(c, d))
            .detail(() -> {
                Design d = c.shipyard().design();
                if (d instanceof rotp.model.ships.ShipDesign)
                    return ShipAccessibility.full((rotp.model.ships.ShipDesign) d);
                return "Selected design " + designName(c) + ". Left and Right arrows choose another design.";
            }));
        items.add(AccessItem.of(() -> "Ship build limit: " + buildLimit(c))
            .onAdjust(d -> adjustBuildLimit(c, d))
            .detail(() -> "Maximum number of ships this colony builds; none means no limit. Left and Right arrows change it."));
        items.add(AccessItem.of(() -> "Missile base target: " + c.defense().maxBases() + ", currently " + c.defense().missileBases())
            .onAdjust(d -> adjustMaxBases(c, d))
            .detail(() -> "Number of missile bases the defense spending builds up to. Left and Right arrows change it."));
        items.add(FinanceAccessibility.transferItem(c));
        items.add(AccessItem.of(() -> "Colony overview")
            .detail(() -> colonyOverview(s)));
        return items;
    }
}
