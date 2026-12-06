/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.game;

import java.util.ArrayList;
import java.util.List;
import rotp.model.colony.Colony;
import rotp.model.empires.Empire;
import rotp.ui.access.AccessItem;
import rotp.ui.access.AccessMenu;
import rotp.ui.access.AccessibilityManager;
import rotp.ui.access.Fmt;
import rotp.ui.access.speech.SpeechManager;
import static rotp.ui.access.game.G.g;

/**
 * The empire's finances, as the colonies screen shows them: treasury, reserve
 * tax, income and the costs paid from colony production. Changes use the same
 * Empire methods as the treasury panel and the transfer dialog.
 */
public final class FinanceAccessibility {
    private FinanceAccessibility() { }

    /** Steps of the transfer amount, as in the game's transfer dialog. */
    static final int TRANSFER_STEPS = 50;

    static Empire pl() { return g.player(); }
    static void say(String s) { SpeechManager.instance().say(s); }

    /** A cost in BC and as a share of total production, like the game's "costs" panel. */
    static String cost(String label, float bc, float share) {
        if (Float.isNaN(share) || Float.isInfinite(share))
            share = 0;
        return label + " " + Fmt.num(bc) + " BC, " + Fmt.num(share * 100) + " percent";
    }
    public static String taxLine() {
        Empire p = pl();
        if (p.empireTaxLevel() == 0)
            return "Reserve tax 0 percent, no tax collected";
        String s = "Reserve tax " + p.empireTaxLevel() + " percent, adds " + Fmt.num(p.empireTaxRevenue()) + " BC per year to the treasury";
        if (p.empireTaxRevenue() <= 0 && p.empireTaxOnlyDeveloped())
            s += ", because only fully developed colonies are taxed and none is yet";
        return s;
    }
    public static String developedLine() {
        return "Tax only fully developed colonies: " + (pl().empireTaxOnlyDeveloped() ? "on" : "off");
    }
    public static String incomeLine() {
        Empire p = pl();
        return "Income: trade " + Fmt.num(p.netTradeIncome()) + " BC, colony production "
                + Fmt.num(p.totalPlanetaryIncome()) + " BC, total " + Fmt.num(p.totalIncome()) + " BC";
    }
    public static String costsLine() {
        Empire p = pl();
        List<String> c = new ArrayList<>();
        c.add(cost("ship maintenance", p.totalShipMaintenanceCost(), p.shipMaintCostPerBC()));
        c.add(cost("missile bases", p.totalMissileBaseCost(), p.missileBaseCostPerBC()));
        c.add(cost("stargates", p.totalStargateCost(), p.stargateCostPerBC()));
        c.add(cost("spying", p.empireExternalSpyingCost(), p.totalSpyCostPct()));
        c.add(cost("internal security", p.empireInternalSecurityCost(), p.internalSecurityCostPct()));
        return "Costs paid from colony production: " + Fmt.join(c, ", ");
    }
    /** The finance report (Ctrl+Shift+T). */
    public static String report() {
        if (!GameStatusAccessibility.gameRunning())
            return "No game in progress.";
        List<String> parts = new ArrayList<>();
        parts.add("Treasury " + Fmt.bc(pl().totalReserve()));
        parts.add(taxLine());
        parts.add(incomeLine());
        parts.add(costsLine());
        return Fmt.sentences(parts);
    }

    static boolean adjustTax(int dir) {
        boolean ok = dir > 0 ? pl().incrementEmpireTaxLevel() : pl().decrementEmpireTaxLevel();
        if (ok) g.softClick(); else g.misClick();
        PlanetAccessibility.repaintMap();
        return ok;
    }
    static void toggleDeveloped() {
        pl().toggleEmpireTaxOnlyDeveloped();
        g.softClick();
        PlanetAccessibility.repaintMap();
    }
    /** Items of the Treasury menu: the report, the reserve tax and the developed-only option. */
    public static List<AccessItem> treasuryItems() {
        List<AccessItem> items = new ArrayList<>();
        items.add(AccessItem.of(() -> "Treasury " + Fmt.bc(pl().totalReserve()))
            .detail(FinanceAccessibility::report)
            .onActivate(() -> SpeechManager.instance().force(report())));
        items.add(AccessItem.of(FinanceAccessibility::taxLine)
            .onAdjust(FinanceAccessibility::adjustTax)
            .detail(() -> taxLine() + ". Each taxed colony pays this share of its production and half of it reaches the treasury; the tax is taken before the colony's spending. Blockaded colonies pay none. Left and Right arrows change it, from 0 to " + pl().maxEmpireTaxLevel() + " percent."));
        items.add(AccessItem.of(FinanceAccessibility::developedLine)
            .onToggle(FinanceAccessibility::toggleDeveloped)
            .onActivate(FinanceAccessibility::toggleDeveloped)
            .detail(() -> developedLine() + ". When on, colonies that are still growing pay no reserve tax. Space or Enter switches it."));
        items.add(AccessItem.of(FinanceAccessibility::incomeLine));
        items.add(AccessItem.of(FinanceAccessibility::costsLine));
        return items;
    }
    public static void openTreasuryMenu() {
        AccessibilityManager.instance().openMenu(new AccessMenu("Treasury", FinanceAccessibility::treasuryItems));
    }

    /** BC sent for a number of steps out of TRANSFER_STEPS, computed like the transfer dialog. */
    static int transferAmount(int steps) {
        return (int) ((float) steps / TRANSFER_STEPS * pl().totalReserve());
    }
    /** Steps the transfer dialog starts with: what the colony can still use this turn. */
    static int defaultSteps(Colony c) {
        float total = pl().totalReserve();
        if (total <= 0)
            return 0;
        int steps = (int) Math.ceil(TRANSFER_STEPS * c.maxReserveNeeded() / total);
        return Math.max(0, Math.min(TRANSFER_STEPS, steps));
    }
    /**
     * Amount chosen per colony, kept outside the menu item because menus rebuild
     * their items. A choice counts only while the treasury holds the same sum.
     */
    static final java.util.Map<Colony, float[]> chosen = new java.util.WeakHashMap<>();
    static int steps(Colony c) {
        float[] v = chosen.get(c);
        if (v == null || v[1] != pl().totalReserve())
            return defaultSteps(c);
        return (int) v[0];
    }
    static void steps(Colony c, int n) {
        chosen.put(c, new float[] { n, pl().totalReserve() });
    }
    /** Colony menu item: send treasury funds to the colony, as "Transfer funds from treasury" does. */
    public static AccessItem transferItem(Colony c) {
        return AccessItem.of(() -> {
                if ((int) pl().totalReserve() <= 0)
                    return "Send treasury funds: the treasury is empty";
                return "Send treasury funds: " + transferAmount(steps(c)) + " BC of " + Fmt.bc(pl().totalReserve())
                        + (c.reserveIncome() > 0 ? ", " + Fmt.bc(c.reserveIncome()) + " already sent this turn" : "");
            })
            .onAdjust(dir -> {
                if ((int) pl().totalReserve() <= 0) {
                    g.misClick();
                    return;
                }
                int now = steps(c);
                int n = Math.max(0, Math.min(TRANSFER_STEPS, now + dir));
                if (n == now) {
                    g.misClick();
                    return;
                }
                steps(c, n);
                g.softClick();
            })
            .onActivate(() -> {
                if ((int) pl().totalReserve() <= 0) {
                    say("The treasury is empty.");
                    return;
                }
                int amount = transferAmount(steps(c));
                if (amount <= 0) {
                    say("Choose an amount with the Left and Right arrows first.");
                    return;
                }
                FleetActions.confirm("Send " + amount + " BC from the treasury to this colony?", () -> {
                    pl().allocateReserve(c, amount);
                    chosen.remove(c);
                    PlanetAccessibility.repaintMap();
                    say("Sent " + amount + " BC. Treasury " + Fmt.bc(pl().totalReserve()) + ".");
                });
            })
            .detail(() -> "Sends money from the empire treasury to this colony, to add to its production this turn. The colony can use up to "
                    + Fmt.bc(c.maxReserveUseable()) + ". Left and Right arrows choose the amount in steps of one fiftieth of the treasury; it starts at what the colony can still use. Enter sends it.");
    }
}
