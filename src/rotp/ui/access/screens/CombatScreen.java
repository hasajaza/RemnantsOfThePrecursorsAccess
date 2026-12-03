/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.screens;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import rotp.model.combat.CombatStack;
import rotp.model.combat.ShipCombatManager;
import rotp.model.combat.ShipCombatResults;
import rotp.model.empires.Empire;
import rotp.model.ships.ShipDesign;
import rotp.ui.access.AccessItem;
import rotp.ui.access.AccessMenu;
import rotp.ui.access.AccessScreen;
import rotp.ui.access.Command;
import rotp.ui.access.Fmt;
import rotp.ui.access.game.FleetActions;
import rotp.ui.combat.ShipBattleUI;
import static rotp.ui.access.screens.Bases.BASE;

/**
 * Tactical space combat as text. The battle grid is 10 columns by 8 rows.
 * Arrow keys move a cursor over the grid and read each cell. When it is
 * one of your ships' turn, the actions the game offers for the cursor cell
 * (move, fire, retreat, done...) are read and chosen with the game's own
 * number keys 1 to 8, or from the Enter menu. The combat itself is
 * computed by the game exactly as with the mouse.
 */
public class CombatScreen extends AccessScreen {
    private final ShipBattleUI ui;
    private Map<CombatStack, String> lastState = new HashMap<>();
    private CombatStack lastCurrent;

    public CombatScreen(ShipBattleUI ui) { this.ui = ui; }
    ShipCombatManager mgr() { return ui.accessManager(); }

    @Override
    public String name() { return "Space combat"; }
    @Override
    public String summary() {
        if (ui.accessResultShown())
            return results();
        ShipCombatManager m = mgr();
        StringBuilder sb = new StringBuilder();
        sb.append("At ").append(m.system() == null ? "deep space" : BASE.player().sv.name(m.system().id)).append(". ");
        sb.append(forces());
        sb.append(turnText());
        sb.append(" Arrow keys move the grid cursor, Enter lists actions, F1 for all combat keys.");
        return sb.toString();
    }
    @Override
    public String selection() { return cellText(ui.accessCursorX(), ui.accessCursorY(), true); }
    @Override
    public String context() {
        CombatStack st = mgr().stackAt(ui.accessCursorX(), ui.accessCursorY());
        return st == null ? selection() : stackDetail(st);
    }
    @Override
    public List<String> actions() {
        List<String> a = new ArrayList<>();
        a.add("Arrow keys: move the grid cursor and read the cell");
        a.add("Enter: list the actions possible on the cursor cell and choose one");
        a.add("Number keys 1 to 8: perform action 1 to 8 on the cursor cell, as in the game");
        a.add(manager().keyName(Command.COMBAT_NEXT_STACK) + " and " + manager().keyName(Command.COMBAT_PREV_STACK) + ": move the cursor to the next or previous ship or planet");
        a.add(manager().keyName(Command.COMBAT_CURSOR_HOME) + ": move the cursor to the ship whose turn it is");
        a.add(manager().keyName(Command.COMBAT_LIST) + ": list all forces with their positions");
        a.add("N: end this ship's turn and go to the next. R: retreat the current ship. A: let the battle play automatically");
        a.add("Escape: resolve the rest of the battle automatically, after confirmation; after the battle, Escape leaves");
        return a;
    }

    // ------------------------------------------------------------------ text
    static String owner(CombatStack st) {
        if (st.isMonster())
            return "monster";
        if (st.empire == null)
            return "";
        if (st.empire.isPlayer())
            return "your";
        return st.empire.raceName();
    }
    static String stackName(CombatStack st) {
        ShipDesign d = st.design();
        String n;
        if (st.isColony())
            n = "planet " + st.name();
        else if (d != null)
            n = Fmt.plural(st.num, d.name());
        else
            n = st.name();
        return owner(st) + " " + n;
    }
    static String hitsText(CombatStack st) {
        if (st.isColony())
            return "";
        return ", hits " + Fmt.num(st.hits) + " of " + Fmt.num(st.maxHits) + (st.num > 1 ? " on the damaged ship" : "");
    }
    String stackLine(CombatStack st) {
        ShipCombatManager m = mgr();
        String s = stackName(st) + hitsText(st);
        if (st.shield > 0)
            s += ", shield " + Fmt.num(st.shield);
        if (st == m.currentStack())
            s += ", acting now";
        if (st.inStasis)
            s += ", in stasis";
        if (st.cloaked)
            s += ", cloaked";
        return s;
    }
    String stackDetail(CombatStack st) {
        ShipCombatManager m = mgr();
        List<String> parts = new ArrayList<>();
        parts.add(stackLine(st) + ", at " + pos(st.x, st.y));
        if (st.isPlayer() || m.canScan(BASE.player(), st)) {
            parts.add("Speed " + Fmt.num(st.maxMove) + ", moves left " + Fmt.num(st.move));
            parts.add("Beam defense " + Fmt.num(st.beamDefense()) + ", missile defense " + Fmt.num(st.missileDefense()) + ", attack level " + Fmt.num(st.attackLevel));
            List<String> w = new ArrayList<>();
            for (int i=0;i<st.numWeapons();i++)
                if (st.wpnCount(i) > 0)
                    w.add(st.wpnCount(i) + " " + st.wpnName(i));
            if (!w.isEmpty())
                parts.add("Weapons: " + Fmt.join(w, ", "));
        }
        else
            parts.add("Not scanned: details unknown");
        return Fmt.sentences(parts);
    }
    static String pos(int x, int y) { return "column " + (x+1) + ", row " + (y+1); }
    String cellText(int x, int y, boolean withActions) {
        ShipCombatManager m = mgr();
        CombatStack st = m.stackAt(x, y);
        CombatStack cur = m.currentStack();
        StringBuilder sb = new StringBuilder();
        sb.append(pos(x, y)).append(": ");
        if (st == null)
            sb.append(m.validSquare(x, y) ? "empty" : "blocked, asteroids");
        else
            sb.append(stackLine(st));
        if (cur != null && !(cur.x == x && cur.y == y))
            sb.append(", ").append(cur.movePointsTo(x, y)).append(" moves from the acting ship");
        if (withActions) {
            List<String> acts = ui.accessActions();
            if (!acts.isEmpty()) {
                sb.append(". Actions: ");
                for (int i=0;i<acts.size();i++)
                    sb.append(i+1).append(", ").append(acts.get(i)).append(i < acts.size()-1 ? "; " : ".");
            }
        }
        return sb.toString();
    }
    String forces() {
        ShipCombatManager m = mgr();
        Map<String, Integer> mine = new HashMap<>(), theirs = new HashMap<>();
        int myN = 0, theirN = 0;
        for (CombatStack st : m.activeStacks()) {
            if (st.isMissile())
                continue;
            if (st.isPlayer())
                myN += st.isColony() ? 0 : st.num;
            else
                theirN += st.isColony() ? 0 : st.num;
        }
        return "Your ships: " + myN + ". Opposing ships: " + theirN + ". ";
    }
    String turnText() {
        ShipCombatManager m = mgr();
        CombatStack cur = m.currentStack();
        if (m.combatIsFinished())
            return "The battle is over. Press Escape for the results.";
        if (cur == null)
            return "";
        if (cur.isPlayer() && !cur.usingAI())
            return "Your turn: " + stackName(cur) + " at " + pos(cur.x, cur.y) + ", moves left " + Fmt.num(cur.move) + ".";
        return "Acting: " + stackName(cur) + ".";
    }
    String results() {
        ShipCombatManager m = mgr();
        ShipCombatResults r = m.results();
        List<String> parts = new ArrayList<>();
        Empire v = r.victor();
        parts.add(v == null ? (r.isMonsterAttack() ? "The monster prevails." : "No victor.")
                : v.isPlayer() ? "Victory." : r.victorName() + " victorious.");
        addShips(parts, "Destroyed", r.shipsDestroyed());
        addShips(parts, "Retreated", r.shipsRetreated());
        if (r.basesDestroyed() > 0)
            parts.add("Missile bases destroyed: " + r.basesDestroyed());
        if (r.popDestroyed() > 0)
            parts.add("Population lost: " + r.popDestroyed());
        if (r.factoriesDestroyed() > 0)
            parts.add("Factories destroyed: " + r.factoriesDestroyed());
        parts.add("Press Escape to continue.");
        return Fmt.sentences(parts);
    }
    static void addShips(List<String> parts, String label, Map<ShipDesign, Integer> map) {
        if (map == null || map.isEmpty())
            return;
        List<String> s = new ArrayList<>();
        for (Map.Entry<ShipDesign, Integer> e : map.entrySet()) {
            ShipDesign d = e.getKey();
            String who = d.empire() == null ? "" : d.empire().isPlayer() ? "your " : d.empire().raceName() + " ";
            s.add(e.getValue() + " " + who + d.name());
        }
        parts.add(label + ": " + Fmt.join(s, ", "));
    }

    // ------------------------------------------------------------------ keys
    private void moveCursor(int dx, int dy) {
        int x = ui.accessCursorX() + dx;
        int y = ui.accessCursorY() + dy;
        if (x < 0 || y < 0 || x >= ShipBattleUI.accessGridWidth() || y >= ShipBattleUI.accessGridHeight()) {
            speak("Edge of the battle grid.");
            return;
        }
        ui.accessCursor(x, y);
        speak(cellText(x, y, true));
    }
    private List<CombatStack> stacksInOrder() {
        List<CombatStack> list = new ArrayList<>();
        for (CombatStack st : mgr().activeStacks())
            if (!st.isMissile() && st.visible)
                list.add(st);
        list.sort((a, b) -> a.y != b.y ? Integer.compare(a.y, b.y) : Integer.compare(a.x, b.x));
        return list;
    }
    private void cycleStack(int dir) {
        List<CombatStack> list = stacksInOrder();
        if (list.isEmpty())
            return;
        CombatStack here = mgr().stackAt(ui.accessCursorX(), ui.accessCursorY());
        int i = list.indexOf(here);
        int n = list.size();
        CombatStack next = list.get(i < 0 ? 0 : ((i + dir) % n + n) % n);
        ui.accessCursor(next.x, next.y);
        speak(cellText(next.x, next.y, true));
    }
    private void openActionMenu() {
        ui.accessRefresh();
        final List<String> acts = ui.accessActions();
        final int cx = ui.accessCursorX(), cy = ui.accessCursorY();
        AccessMenu m = new AccessMenu("Actions for " + pos(cx, cy), () -> {
            List<AccessItem> items = new ArrayList<>();
            for (int i=0;i<acts.size();i++) {
                final int n = i+1;
                items.add(AccessItem.of(n + ": " + acts.get(i))
                    .enabledWhen(() -> ui.accessActionUsable(n))
                    .onActivate(() -> perform(n)));
            }
            if (!mgr().combatIsFinished()) {
                items.add(AccessItem.of("Next ship, end this ship's turn").onActivate(this::nextStack));
                items.add(AccessItem.of("Resolve the battle automatically").onActivate(() ->
                    FleetActions.confirm("Resolve the rest of the battle automatically?", ui::accessAutoResolve)));
                items.add(AccessItem.of("Retreat all your ships").onActivate(() ->
                    FleetActions.confirm("Retreat all your ships from the battle?", ui::accessRetreatAll)));
            }
            return items;
        }).closeOnActivate(true);
        manager().openMenu(m);
    }
    private void perform(int n) {
        snapshot();
        ui.accessAction(n);
        javax.swing.SwingUtilities.invokeLater(this::reportChanges);
    }
    private void nextStack() {
        snapshot();
        ui.accessNextStack();
        javax.swing.SwingUtilities.invokeLater(this::reportChanges);
    }
    @Override
    public boolean handleCommand(Command c, KeyEvent e) {
        if (ui.accessResultShown()) {
            if (c == Command.NAV_BACK || c == Command.NAV_ACTIVATE) {
                ui.accessFinish();
                return true;
            }
            return false;
        }
        switch (c) {
            case NAV_PREV:     moveCursor(0, -1); return true;
            case NAV_NEXT:     moveCursor(0, 1);  return true;
            case NAV_DECREASE: moveCursor(-1, 0); return true;
            case NAV_INCREASE: moveCursor(1, 0);  return true;
            case NAV_ACTIVATE: openActionMenu();  return true;
            case COMBAT_NEXT_STACK: cycleStack(1);  return true;
            case COMBAT_PREV_STACK: cycleStack(-1); return true;
            case COMBAT_CURSOR_HOME: {
                CombatStack cur = mgr().currentStack();
                if (cur != null) {
                    ui.accessCursor(cur.x, cur.y);
                    speak(cellText(cur.x, cur.y, true));
                }
                return true;
            }
            case COMBAT_LIST: {
                List<String> parts = new ArrayList<>();
                for (CombatStack st : stacksInOrder())
                    parts.add(stackLine(st) + ", " + pos(st.x, st.y));
                speech().force(Fmt.sentences(parts));
                return true;
            }
            case NAV_BACK:
                FleetActions.confirm("Resolve the rest of the battle automatically?", ui::accessFinish);
                return true;
            default:
                return false;
        }
    }
    @Override
    public void afterGameKey(KeyEvent e) {
        int k = e.getKeyCode();
        if ((k >= KeyEvent.VK_1 && k <= KeyEvent.VK_8) || k == KeyEvent.VK_N || k == KeyEvent.VK_R)
            reportChanges();
    }

    // ------------------------------------------------------------------ change tracking
    private static String state(CombatStack st) {
        return st.num + "/" + Math.round(st.hits) + "/" + st.x + "/" + st.y + "/" + st.destroyed();
    }
    private void snapshot() {
        Map<CombatStack, String> m = new HashMap<>();
        for (CombatStack st : mgr().allStacks())
            if (!st.isMissile())
                m.put(st, state(st));
        lastState = m;
    }
    /** Describe what changed since the last snapshot: losses, damage, movement. */
    private void reportChanges() {
        ShipCombatManager m = mgr();
        List<String> parts = new ArrayList<>();
        for (CombatStack st : m.allStacks()) {
            if (st.isMissile())
                continue;
            String before = lastState.get(st);
            if (before == null)
                continue;
            String[] b = before.split("/");
            int num0 = Integer.parseInt(b[0]);
            long hits0 = Long.parseLong(b[1]);
            int x0 = Integer.parseInt(b[2]), y0 = Integer.parseInt(b[3]);
            if (st.destroyed() || !m.activeStacks().contains(st) && st.num < num0) {
                if (!"true".equals(b[4]))
                    parts.add(stackName(st) + " destroyed or gone");
                continue;
            }
            if (st.num < num0)
                parts.add(owner(st) + " " + (st.design() == null ? st.name() : st.design().name()) + ": " + Fmt.plural(num0 - st.num, "ship") + " lost, " + st.num + " left");
            else if (Math.round(st.hits) < hits0)
                parts.add(stackName(st) + " damaged, hits " + Fmt.num(st.hits));
            if (st.x != x0 || st.y != y0)
                parts.add(stackName(st) + " moved to " + pos(st.x, st.y));
        }
        snapshot();
        if (!parts.isEmpty())
            speak(Fmt.sentences(parts));
    }
    @Override
    public void onShow() {
        snapshot();
        lastCurrent = mgr().currentStack();
    }
    @Override
    public Object stateKey() {
        ShipCombatManager m = mgr();
        CombatStack cur = m.currentStack();
        return ui.accessResultShown() + "/" + (cur == null ? "" : System.identityHashCode(cur)) + "/" + m.performingStackTurn;
    }
    @Override
    public void onStateChanged() {
        if (ui.accessResultShown()) {
            speak(results());
            return;
        }
        ShipCombatManager m = mgr();
        if (m.performingStackTurn)
            return;
        reportChanges();
        CombatStack cur = m.currentStack();
        if (cur != null && cur != lastCurrent) {
            lastCurrent = cur;
            if (cur.isPlayer() && !cur.usingAI()) {
                ui.accessCursor(cur.x, cur.y);
                speakQueued(turnText());
            }
        }
    }
}
