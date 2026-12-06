/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access;

import java.awt.event.KeyEvent;
import java.io.File;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import rotp.model.game.GameSession;

/**
 * Integration test: starts the real game under a (virtual) display,
 * drives it only with the keyboard through java.awt.Robot, and checks the
 * spoken output of the accessibility layer. It then plays a number of
 * turns automatically, answering every screen that appears with the
 * keyboard, to exercise turn events (research choices, news, diplomacy,
 * combat...). No screen reader is involved: speech is captured from
 * SpeechManager. Run with -Drotp.access.debug=true.
 *
 * Arguments: [turns] [report file]
 */
public class IntegrationTest {
    final GameDriver d;
    final List<String> results = new ArrayList<>();
    final Map<String, Integer> screensSeen = new LinkedHashMap<>();
    int failures = 0;

    IntegrationTest() throws Exception { d = new GameDriver(); }

    void check(String name, boolean ok, String info) {
        results.add((ok ? "PASS " : "FAIL ") + name + (info == null || info.isEmpty() ? "" : " -- " + info));
        if (!ok)
            failures++;
        System.out.println((ok ? "PASS " : "FAIL ") + name);
    }
    static String screenName() {
        AccessScreen s = AccessibilityManager.instance().currentScreen();
        return s == null ? "none" : s.getClass().getSimpleName() + ":" + s.name();
    }
    /** The number after prefix in the last announcement that has it, or "". */
    static String amountIn(List<String> said, String prefix) {
        for (int i=said.size()-1;i>=0;i--) {
            int k = said.get(i).indexOf(prefix);
            if (k >= 0)
                return said.get(i).substring(k + prefix.length()).replaceAll("^(\\d+).*$", "$1");
        }
        return "";
    }
    static boolean has(List<String> said, String text) {
        for (String s : said)
            if (s.toLowerCase().contains(text.toLowerCase()))
                return true;
        return false;
    }
    void startNewGame() {
        d.mark();
        check("startup announcement", d.waitFor("accessibility mod", 30000), null);
        check("main menu announced", d.waitFor("Main menu", 30000), null);
        GameDriver.sleep(1500);
        List<String> s = d.press(KeyEvent.VK_F1);
        check("F1 opens accessibility help", has(s, "Accessibility help"), String.join(" | ", s));
        s = d.press(KeyEvent.VK_DOWN);
        check("help list navigable", !s.isEmpty(), String.join(" | ", s));
        s = d.press(KeyEvent.VK_ESCAPE);
        check("Escape closes help", has(s, "Closed"), String.join(" | ", s));
        s = d.press(KeyEvent.VK_F5);
        check("F5 status without game", has(s, "No game in progress"), String.join(" | ", s));
        s = d.press(KeyEvent.VK_F3);
        check("F3 repeats last announcement", has(s, "No game in progress"), String.join(" | ", s));
        s = d.press(KeyEvent.VK_HOME);
        s = d.press(KeyEvent.VK_DOWN);
        check("main menu arrow navigation", has(s, "New Game"), String.join(" | ", s));
        d.press(KeyEvent.VK_ENTER);
        check("race selection screen", d.waitFor("choose your race", 10000), null);
        s = d.press(KeyEvent.VK_RIGHT);
        check("race can be changed with arrows", has(s, "Race:"), String.join(" | ", s));
        d.press(KeyEvent.VK_DOWN);
        d.press(KeyEvent.VK_DOWN);
        d.press(KeyEvent.VK_ENTER);
        d.type("Tester");
        s = d.press(KeyEvent.VK_ENTER);
        check("leader name typed", has(s, "Leader name: Tester"), String.join(" | ", s));
        d.press(KeyEvent.VK_DOWN);
        d.press(KeyEvent.VK_DOWN);
        s = d.press(KeyEvent.VK_RIGHT);
        check("colour changed", has(s, "Empire colour"), String.join(" | ", s));
        d.press(KeyEvent.VK_DOWN);
        d.press(KeyEvent.VK_ENTER);
        check("galaxy setup screen", d.waitFor("galaxy setup", 10000), null);
        d.press(KeyEvent.VK_DOWN);
        s = d.press(KeyEvent.VK_LEFT);
        check("galaxy size changed", has(s, "Galaxy size"), String.join(" | ", s));
        d.press(KeyEvent.VK_END);
        d.press(KeyEvent.VK_UP);
        s = d.press(KeyEvent.VK_ENTER);
        check("start game asks for confirmation", has(s, "Start a new game"), String.join(" | ", s));
        d.mark();
        d.key(KeyEvent.VK_ENTER);
        check("introduction screen", d.waitFor("Introduction", 90000), null);
        GameDriver.sleep(1000);
        d.press(KeyEvent.VK_END);
        d.mark();
        d.key(KeyEvent.VK_ENTER);
        GameDriver.sleep(2500);
        // the game shows its own help overlay on the first turn
        if (screenName().contains("HelpScreen")) {
            check("game help overlay read", has(d.sinceMark(), "Game help"), null);
            d.press(KeyEvent.VK_ESCAPE);
            GameDriver.sleep(1000);
        }
    }
    void mapChecks() {
        List<String> s = d.press(KeyEvent.VK_F2);
        check("F2 reads galaxy map", has(s, "map") || has(s, "Advisor"), String.join(" | ", s));
        // close advisor prompts first
        for (int i=0;i<5 && screenName().contains("Galaxy") && !((rotp.ui.access.game.GalaxyMapAccessibility) AccessibilityManager.instance().currentScreen()).isPlainMap();i++) {
            d.press(KeyEvent.VK_ENTER);
            GameDriver.sleep(800);
        }
        s = d.press(KeyEvent.VK_F5);
        check("F5 game status", has(s, "Year") && has(s, "Treasury"), String.join(" | ", s));
        s = d.press(KeyEvent.VK_DOWN);
        check("system list moves", !s.isEmpty(), String.join(" | ", s));
        s = d.press(KeyEvent.VK_F8);
        check("F8 details of system", !s.isEmpty(), String.join(" | ", s));
        s = d.press(KeyEvent.VK_PAGE_DOWN);
        check("PageDown switches list", !s.isEmpty(), String.join(" | ", s));
        s = d.press(KeyEvent.VK_UP, true, false);
        check("grid cursor moves", has(s, "sector") || has(s, "edge"), String.join(" | ", s));
        s = d.press(KeyEvent.VK_C, true, true);
        check("colony summary", has(s, "colon"), String.join(" | ", s));
        s = d.press(KeyEvent.VK_R, true, true);
        check("research summary", has(s, "research") || has(s, "Research"), String.join(" | ", s));
        s = d.press(KeyEvent.VK_L, true, true);
        check("fleet summary", has(s, "fleet") && has(s, "alien fleet"), String.join(" | ", s));
        s = d.press(KeyEvent.VK_T, true, true);
        check("finance report key", has(s, "Treasury") && has(s, "Reserve tax") && has(s, "Costs"), String.join(" | ", s));
        d.press(KeyEvent.VK_HOME);
        s = d.press(KeyEvent.VK_ENTER);
        GameDriver.sleep(500);
        check("system action menu opens", !s.isEmpty() && screenName().startsWith("AccessMenu"), String.join(" | ", s));
        // move spending to research with the arrow keys, as a player would
        boolean found = false;
        for (int i=0;i<20 && !found;i++) {
            s = d.press(KeyEvent.VK_DOWN);
            found = has(s, "Tech ") && has(s, "percent");
        }
        check("research spending item reachable", found, String.join(" | ", s));
        float before = GameSession.instance().galaxy().player().totalPlanetaryResearch();
        for (int i=0;i<10;i++)
            s = d.press(KeyEvent.VK_RIGHT);
        float after = GameSession.instance().galaxy().player().totalPlanetaryResearch();
        check("research spending raised with Right arrow", after > before, before + " -> " + after + " | " + String.join(" | ", s));
        d.press(KeyEvent.VK_ESCAPE);
        s = d.press(KeyEvent.VK_F1, true, false);
        check("Ctrl+F1 accessibility settings", has(s, "Accessibility settings"), String.join(" | ", s));
        s = d.press(KeyEvent.VK_RIGHT);
        check("verbosity adjustable", has(s, "Verbosity"), String.join(" | ", s));
        d.press(KeyEvent.VK_LEFT);
        d.press(KeyEvent.VK_ESCAPE);
        s = d.press(KeyEvent.VK_F, true, true);
        check("search prompt", has(s, "Find system"), String.join(" | ", s));
        d.type("zzz");
        s = d.press(KeyEvent.VK_ENTER);
        check("search with no match reported", !s.isEmpty(), String.join(" | ", s));
    }
    /** The management screens opened with the game's own keys from the galaxy map. */
    void managementChecks() {
        for (int i=0;i<5 && screenName().startsWith("AccessMenu");i++)
            d.press(KeyEvent.VK_ESCAPE);
        GameDriver.sleep(500);
        check("back on galaxy map", screenName().startsWith("GalaxyMap"), screenName());
        String[][] screens = { {"C", "Colonies"}, {"S", "Systems"}, {"F", "Fleets"}, {"R", "Races and diplomacy"}, {"D", "Ship design"} };
        for (String[] sc : screens) {
            d.mark();
            d.key(KeyEvent.getExtendedKeyCodeForChar(sc[0].toLowerCase().charAt(0)));
            boolean ok = d.waitFor(sc[1], 5000);
            check(sc[1] + " screen announced", ok, screenName() + " | " + String.join(" | ", d.sinceMark()));
            List<String> s = d.press(KeyEvent.VK_DOWN);
            check(sc[1] + " list readable", !s.isEmpty(), String.join(" | ", s));
            if (sc[0].equals("C")) {
                // the second item is the treasury
                check("treasury item on colonies screen", has(s, "Treasury") && has(s, "reserve tax"), String.join(" | ", s));
                s = d.press(KeyEvent.VK_ENTER);
                GameDriver.sleep(400);
                check("treasury menu opens", screenName().startsWith("AccessMenu") && has(s, "Treasury"), String.join(" | ", s));
                s = d.press(KeyEvent.VK_F8);
                check("finance report", has(s, "Income") && has(s, "ship maintenance") && has(s, "internal security"), String.join(" | ", s));
                d.press(KeyEvent.VK_DOWN);
                int taxBefore = GameSession.instance().galaxy().player().empireTaxLevel();
                s = d.press(KeyEvent.VK_RIGHT);
                check("reserve tax raised with Right arrow", GameSession.instance().galaxy().player().empireTaxLevel() == taxBefore + 1 && has(s, "Reserve tax"), String.join(" | ", s));
                d.press(KeyEvent.VK_LEFT);
                check("reserve tax lowered again", GameSession.instance().galaxy().player().empireTaxLevel() == taxBefore, null);
                d.press(KeyEvent.VK_ESCAPE);
                GameDriver.sleep(300);
                // a new empire's treasury is empty: put 100 BC in it to try the transfer
                rotp.model.empires.Empire pl = GameSession.instance().galaxy().player();
                pl.addToTreasury(100);
                s = d.press(KeyEvent.VK_DOWN);
                s = d.press(KeyEvent.VK_ENTER);
                GameDriver.sleep(400);
                check("colony menu opens", screenName().startsWith("AccessMenu") && has(s, "percent"), String.join(" | ", s));
                boolean transfer = false;
                for (int i=0;i<15 && !transfer;i++) {
                    s = d.press(KeyEvent.VK_DOWN);
                    transfer = has(s, "Send treasury funds");
                }
                check("colony menu has Send treasury funds", transfer && has(s, "of 100 BC"), String.join(" | ", s));
                String first = amountIn(s, "Send treasury funds: ");
                d.press(KeyEvent.VK_RIGHT);
                s = d.press(KeyEvent.VK_RIGHT);
                String picked = amountIn(s, "Send treasury funds: ");
                check("transfer amount changed with Right arrow", !picked.isEmpty() && !picked.equals(first), first + " -> " + picked + " | " + String.join(" | ", s));
                s = d.press(KeyEvent.VK_ENTER);
                GameDriver.sleep(300);
                check("transfer asks to confirm the chosen amount", has(s, "Send " + picked + " BC from the treasury to this colony?"), String.join(" | ", s));
                float colonyBefore = GameSession.instance().galaxy().system(pl.capitalSysId()).colony().reserveIncome();
                s = d.press(KeyEvent.VK_ENTER);
                GameDriver.sleep(300);
                float colonyAfter = GameSession.instance().galaxy().system(pl.capitalSysId()).colony().reserveIncome();
                check("treasury funds sent to the colony", !picked.isEmpty() && Math.round(colonyAfter - colonyBefore) == Integer.parseInt(picked)
                        && Math.round(100 - pl.totalReserve()) == Integer.parseInt(picked) && has(s, "Sent " + picked + " BC"),
                        pl.totalReserve() + " BC left, colony " + colonyBefore + " -> " + colonyAfter + " | " + String.join(" | ", s));
                d.press(KeyEvent.VK_ESCAPE);
            }
            if (sc[0].equals("F")) {
                // unexplored systems have no name: destinations give coordinates and a direction
                d.press(KeyEvent.VK_HOME);
                d.press(KeyEvent.VK_ENTER);
                GameDriver.sleep(400);
                boolean dest = false;
                for (int i=0;i<10 && !dest;i++) {
                    s = d.press(KeyEvent.VK_DOWN);
                    dest = has(s, "Choose destination");
                }
                check("fleet menu has Choose destination", dest, String.join(" | ", s));
                s = d.press(KeyEvent.VK_ENTER);
                GameDriver.sleep(400);
                boolean unnamed = false;
                for (int i=0;i<30 && !unnamed;i++) {
                    unnamed = has(s, "unnamed system at x ") && (has(s, "north") || has(s, "south") || has(s, "east") || has(s, "west"));
                    if (!unnamed)
                        s = d.press(KeyEvent.VK_DOWN);
                }
                check("unexplored destination read with coordinates and direction", unnamed, String.join(" | ", s));
                d.press(KeyEvent.VK_ESCAPE);
                d.press(KeyEvent.VK_ESCAPE);
                GameDriver.sleep(400);
            }
            if (sc[0].equals("R")) {
                d.press(KeyEvent.VK_HOME);
                s = d.press(KeyEvent.VK_ENTER);
                check("own empire menu", has(s, "Internal security"), String.join(" | ", s));
                int before = GameSession.instance().galaxy().player().internalSecurity();
                d.press(KeyEvent.VK_RIGHT);
                check("internal security raised", GameSession.instance().galaxy().player().internalSecurity() > before, null);
                d.press(KeyEvent.VK_LEFT);
                boolean incidents = false, trade = false, leader = false, rebellion = false;
                for (int i=0;i<8;i++) {
                    s = d.press(KeyEvent.VK_DOWN);
                    incidents |= has(s, "Your diplomatic incidents");
                    trade |= has(s, "Total trade income");
                    leader |= has(s, "Leader ");
                    rebellion |= has(s, "Rebellion: ");
                }
                check("own empire menu: leader, trade income, incidents", incidents && trade && leader, String.join(" | ", s));
                check("own empire menu: rebellion report", rebellion, String.join(" | ", s));
                d.press(KeyEvent.VK_ESCAPE);
                // rebels and the colony's reserve tax in the colony overview
                {
                    rotp.model.empires.Empire me0 = GameSession.instance().galaxy().player();
                    rotp.model.galaxy.StarSystem capSys = GameSession.instance().galaxy().system(me0.capitalSysId());
                    rotp.model.colony.Colony cap = capSys.colony();
                    int oldRebels = cap.rebels();
                    cap.rebels(2);
                    String ov = rotp.ui.access.game.PlanetAccessibility.colonyOverview(capSys);
                    cap.rebels(oldRebels);
                    check("colony overview reads rebels", ov.contains("2 million rebels"), ov);
                    int oldTax = me0.empireTaxLevel();
                    me0.incrementEmpireTaxLevel();
                    String tax = rotp.ui.access.game.PlanetAccessibility.colonyTaxLine(cap);
                    while (me0.empireTaxLevel() > oldTax && me0.decrementEmpireTaxLevel()) { }
                    check("colony overview reads the colony's reserve tax", tax.startsWith("Reserve tax ") || tax.startsWith("Pays no reserve tax"), tax);
                }
                // the races information for every other empire, whatever the contact: must not fail and must not be empty
                rotp.model.empires.Empire me = GameSession.instance().galaxy().player();
                StringBuilder info = new StringBuilder();
                boolean infoOk = true;
                for (rotp.model.empires.Empire e : GameSession.instance().galaxy().empires()) {
                    if (e == me || me.viewForEmpire(e) == null)
                        continue;
                    try {
                        String line = rotp.ui.access.game.RacesInfo.leader(e) + " | " + rotp.ui.access.game.RacesInfo.attitude(e) + " | "
                                + rotp.ui.access.game.RacesInfo.trade(e) + " | " + rotp.ui.access.game.RacesInfo.foreignRelations(e) + " | "
                                + rotp.ui.access.game.RacesInfo.reportAge(e) + " | " + rotp.ui.access.game.RacesInfo.fleetReport(e);
                        infoOk &= line.contains("Leader") && line.contains("Attitude") && line.contains("Fleet report");
                        if (info.length() == 0)
                            info.append(line);
                    }
                    catch (Throwable t) {
                        infoOk = false;
                        info.append(t);
                    }
                }
                check("races information for other empires", infoOk, info.toString());
            }
            if (sc[0].equals("D")) {
                rotp.model.ships.ShipDesignLab lab = GameSession.instance().galaxy().player().shipLab();
                d.press(KeyEvent.VK_END);
                s = d.press(KeyEvent.VK_ENTER);
                GameDriver.sleep(400);
                check("design editor opens on empty slot", has(s, "Design editor"), String.join(" | ", s));
                d.press(KeyEvent.VK_DOWN);
                d.press(KeyEvent.VK_RIGHT);
                s = d.press(KeyEvent.VK_RIGHT);
                check("hull size changed", has(s, "Hull size: Large"), String.join(" | ", s));
                for (int i=0;i<7;i++)
                    s = d.press(KeyEvent.VK_DOWN);
                check("weapon bank reached", has(s, "Weapon 1"), String.join(" | ", s));
                s = d.press(KeyEvent.VK_RIGHT);
                check("weapon chosen", has(s, "Weapon 1:") && !has(s, "none"), String.join(" | ", s));
                d.press(KeyEvent.VK_DOWN);
                d.press(KeyEvent.VK_RIGHT);
                s = d.press(KeyEvent.VK_RIGHT);
                check("weapon count set", has(s, "count: 2") && has(s, "fit"), String.join(" | ", s));
                d.press(KeyEvent.VK_HOME);
                s = d.press(KeyEvent.VK_HOME);
                check("design status spoken", has(s, "space used"), String.join(" | ", s));
                d.press(KeyEvent.VK_END);
                s = d.press(KeyEvent.VK_ENTER);
                check("create asks for a name", has(s, "Name of the new design"), String.join(" | ", s));
                d.type("Testship");
                s = d.press(KeyEvent.VK_ENTER);
                GameDriver.sleep(500);
                check("design created", lab.designNamed("Testship") != null && lab.designNamed("Testship").active(), String.join(" | ", s));
            }
            d.press(KeyEvent.VK_ESCAPE);
            GameDriver.sleep(800);
            check(sc[1] + ": Escape returns to the map", screenName().startsWith("GalaxyMap"), screenName());
        }
    }
    /** Play turns, answering every screen with the keyboard. */
    void soak(int turns, long maxMs) {
        long end = System.currentTimeMillis() + maxMs;
        int startTurn = rotp.model.galaxy.Galaxy.current() == null ? 0 : rotp.model.galaxy.Galaxy.current().numberTurns();
        int lastTurn = startTurn;
        int summaries = 0;
        int stuck = 0;
        String lastScreen = "";
        while (System.currentTimeMillis() < end) {
            int turn = rotp.model.galaxy.Galaxy.current().numberTurns();
            if (turn != lastTurn) {
                lastTurn = turn;
                if (has(d.sinceMark(), "Turn " + turn))
                    summaries++;
            }
            if (turn - startTurn >= turns)
                break;
            if (GameSession.instance().performingTurn() && screenName().contains("Galaxy")) {
                GameDriver.sleep(300);
                continue;
            }
            String sc = screenName();
            screensSeen.merge(sc.split(":")[0], 1, Integer::sum);
            if (sc.equals(lastScreen))
                stuck++;
            else
                stuck = 0;
            lastScreen = sc;
            if (stuck > 25) {
                results.add("NOTE soak: no progress on screen " + sc + ", pressing Escape");
                d.press(KeyEvent.VK_ESCAPE);
                if (!sc.startsWith("AccessMenu") && !sc.startsWith("Design") && !sc.startsWith("Colonies")
                        && !sc.startsWith("Fleets") && !sc.startsWith("Systems") && !sc.startsWith("Races"))
                    d.press(KeyEvent.VK_ENTER);
                stuck = 0;
                continue;
            }
            if (sc.startsWith("GalaxyMapAccessibility")) {
                rotp.ui.access.game.GalaxyMapAccessibility m = (rotp.ui.access.game.GalaxyMapAccessibility) AccessibilityManager.instance().currentScreen();
                if (m.isPlainMap()) {
                    d.mark();
                    d.key(KeyEvent.VK_N);
                    GameDriver.sleep(1500);
                }
                else
                    d.press(KeyEvent.VK_ENTER);
            }
            else if (sc.startsWith("CombatScreen")) {
                d.press(KeyEvent.VK_TAB);
                d.press(KeyEvent.VK_RIGHT);
                d.press(KeyEvent.VK_ENTER);
                d.press(KeyEvent.VK_ESCAPE);
                d.press(KeyEvent.VK_ESCAPE);
                d.press(KeyEvent.VK_ENTER);
                GameDriver.sleep(1500);
                d.press(KeyEvent.VK_ESCAPE);
            }
            else if (sc.startsWith("GenericScreen") || sc.startsWith("Error"))
                d.press(KeyEvent.VK_ESCAPE);
            else if (sc.startsWith("AccessMenu"))
                d.press(KeyEvent.VK_ENTER);
            else {
                d.press(KeyEvent.VK_F2);
                d.press(KeyEvent.VK_ENTER);
            }
            GameDriver.sleep(400);
        }
        int played = lastTurn - startTurn;
        // compare spoken research data with the raw game model
        rotp.model.empires.Empire pl = GameSession.instance().galaxy().player();
        StringBuilder raw = new StringBuilder("raw model: research " + pl.totalPlanetaryResearch());
        for (int i=0;i<6;i++)
            raw.append(", cat").append(i).append(" alloc ").append(pl.tech().category(i).allocation())
               .append(" current ").append(pl.tech().category(i).currentTech());
        for (rotp.model.galaxy.StarSystem sys : pl.allColonizedSystems())
            raw.append(", ").append(sys.name()).append(" research alloc ").append(sys.colony().allocation(rotp.model.colony.Colony.RESEARCH));
        results.add("NOTE " + raw);
        results.add("NOTE spoken: " + rotp.ui.access.game.GameStatusAccessibility.researchSummary());
        summaries = 0;
        synchronized (d.spoken) {
            for (String sp : d.spoken)
                if (sp.matches("Turn \\d+, year .*"))
                    summaries++;
        }
        check("soak: turns played (" + played + ")", played > 0, "screens seen: " + screensSeen);
        check("soak: turn summaries spoken (" + summaries + ")", summaries > 0, null);
    }
    void writeReport(File f) {
        try (PrintWriter out = new PrintWriter(f, "UTF-8")) {
            out.println("Integration test results (" + new java.util.Date() + ")");
            for (String r : results)
                out.println(r);
            out.println("Hidden internal errors caught by the accessibility layer: " + AccessibilityManager.errorCount());
            out.println("Screens seen during the soak test: " + screensSeen);
            out.println("Failures: " + failures);
            out.println();
            out.println("Full speech transcript:");
            synchronized (d.spoken) {
                for (String s : d.spoken)
                    out.println("  " + s);
            }
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }
    public static void main(String[] args) throws Exception {
        int turns = args.length > 0 ? Integer.parseInt(args[0]) : 30;
        File report = new File(args.length > 1 ? args[1] : "integration-test-report.txt");
        new Thread(() -> rotp.Rotp.main(new String[]{"arg1"}), "game").start();
        IntegrationTest t = new IntegrationTest();
        try {
            t.startNewGame();
            t.mapChecks();
            t.managementChecks();
            t.soak(turns, 8 * 60 * 1000L);
        }
        catch (Throwable e) {
            t.check("test run without exception", false, e.toString());
            e.printStackTrace();
        }
        t.results.add(0, "NOTE speech output used: " + rotp.ui.access.speech.SpeechManager.instance().engineDescription()
                + "; Java " + System.getProperty("java.version") + ", " + System.getProperty("os.name"));
        t.check("no hidden internal errors", AccessibilityManager.errorCount() == 0, "count " + AccessibilityManager.errorCount());
        t.writeReport(report);
        System.out.println("Failures: " + t.failures);
        System.exit(t.failures == 0 ? 0 : 1);
    }
}
