/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.main.overlay;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import rotp.model.empires.Empire;
import rotp.model.empires.EmpireView;
import rotp.model.empires.SabotageMission;
import rotp.model.empires.SpyReport;
import rotp.model.galaxy.StarSystem;
import rotp.model.ships.ShipDesign;
import rotp.model.tech.Tech;
import rotp.model.tech.TechCategory;
import rotp.ui.main.MainUI;
import rotp.util.Base;

/**
 * Accessibility mod: reads the content of galaxy-map overlays (prompts and
 * notices drawn on top of the map) and lists the keys they accept. Lives
 * in the overlay package so it can read the overlays' package-level state
 * without changing the original classes. Every option is carried out by
 * sending the original key to the overlay's own key handler.
 */
public final class OverlayAccess implements Base {
    public static final OverlayAccess instance = new OverlayAccess();
    private OverlayAccess() { }

    /** One choice of an overlay: a label and the key the overlay handles. */
    public static final class Option {
        public final String label;
        public final int keyCode;
        public final int modifiers;
        public Option(String label, int keyCode) { this(label, keyCode, 0); }
        public Option(String label, int keyCode, int modifiers) {
            this.label = label;
            this.keyCode = keyCode;
            this.modifiers = modifiers;
        }
    }

    /** True if the overlay is a prompt or notice (not the plain map). */
    public boolean isPrompt(MapOverlay o) {
        return o != null && !(o instanceof MapOverlayNone);
    }
    public String title(MapOverlay o) {
        if (o instanceof MapOverlayColonizePrompt)   return "Colonize prompt";
        if (o instanceof MapOverlayBombardPrompt)    return ((MapOverlayBombardPrompt) o).bombarded ? "Bombardment results" : "Bombard prompt";
        if (o instanceof MapOverlayBombardedNotice)  return "Bombardment notice";
        if (o instanceof MapOverlayShipCombatPrompt) return "Ship combat prompt";
        if (o instanceof MapOverlaySystemsScouted)   return "Systems explored";
        if (o instanceof MapOverlayShipsConstructed) return "Ships constructed";
        if (o instanceof MapOverlayAllocateSystems)  return "Colonies needing attention";
        if (o instanceof MapOverlayEspionageMission) return "Espionage";
        if (o instanceof MapOverlaySpies)            return "Spy report";
        if (o instanceof MapOverlayAdvice)           return "Advisor";
        if (o instanceof MapOverlayMemoryLow)        return "Memory low";
        if (o instanceof MapOverlayJava32Bit)        return "Java warning";
        if (o instanceof MapOverlayAutosaveFailed)   return "Autosave failed";
        return "Notice";
    }
    /** Identity of the content shown, for change detection. */
    public Object stateKey(MapOverlay o) {
        if (o instanceof MapOverlayBombardPrompt) {
            MapOverlayBombardPrompt b = (MapOverlayBombardPrompt) o;
            return "bombard:" + b.sysId + ":" + b.bombarded;
        }
        if (o instanceof MapOverlaySystemsScouted) {
            MapOverlaySystemsScouted s = (MapOverlaySystemsScouted) o;
            return "scouted:" + s.systemIndex + ":" + s.orderedSystems.size();
        }
        if (o instanceof MapOverlayAllocateSystems) {
            MapOverlayAllocateSystems s = (MapOverlayAllocateSystems) o;
            return "allocate:" + s.systemIndex + ":" + s.orderedSystems.size();
        }
        if (o instanceof MapOverlaySpies)
            return "spies:" + ((MapOverlaySpies) o).selectedEmpireId();
        if (o instanceof MapOverlayColonizePrompt)
            return "colonize:" + ((MapOverlayColonizePrompt) o).sysId;
        if (o instanceof MapOverlayShipCombatPrompt)
            return "combat:" + ((MapOverlayShipCombatPrompt) o).sysId;
        return o == null ? null : o.getClass().getSimpleName();
    }
    private String sysName(int id) {
        String n = player().sv.name(id);
        return n == null || n.isEmpty() ? "an unnamed system" : n;
    }
    private static String clean(String s) {
        return s == null ? "" : s.replace('\n', ' ').replaceAll("\\s+", " ").trim();
    }
    /** Planet notes shown in the prompts (resources, environment, type). */
    private String planetNotes(StarSystem sys) {
        List<String> p = new ArrayList<>();
        Empire pl = player();
        int id = sys.id;
        if (!pl.sv.isScouted(id))
            return "";
        if (sys.planet().type().isAsteroids() || sys.planet().isEnvironmentNone())
            return text("MAIN_SCOUT_NO_PLANET");
        p.add(text("MAIN_SCOUT_TYPE", text(sys.planet().type().key()), (int) sys.planet().maxSize()));
        if (pl.sv.isUltraPoor(id)) p.add(text("MAIN_SCOUT_ULTRA_POOR_DESC"));
        else if (pl.sv.isPoor(id)) p.add(text("MAIN_SCOUT_POOR_DESC"));
        else if (pl.sv.isRich(id)) p.add(text("MAIN_SCOUT_RICH_DESC"));
        else if (pl.sv.isUltraRich(id)) p.add(text("MAIN_SCOUT_ULTRA_RICH_DESC"));
        if (pl.sv.isOrionArtifact(id)) p.add(text("MAIN_SCOUT_ANCIENTS_DESC"));
        else if (pl.sv.isArtifact(id)) p.add(text("MAIN_SCOUT_ARTIFACTS_DESC"));
        if (pl.isEnvironmentHostile(sys)) p.add(text("MAIN_SCOUT_HOSTILE_DESC"));
        else if (pl.isEnvironmentFertile(sys)) p.add(text("MAIN_SCOUT_FERTILE_DESC"));
        else if (pl.isEnvironmentGaia(sys)) p.add(text("MAIN_SCOUT_GAIA_DESC"));
        StringBuilder sb = new StringBuilder();
        for (String s : p)
            sb.append(clean(s)).append(". ");
        return sb.toString().replace("..", ".").trim();
    }
    private String bombardFigures(int pop, int endPop, int fact, int endFact, int bases, int endBases, int shield) {
        return "Population " + endPop + (endPop != pop ? ", lost " + (pop - endPop) : "")
             + ". Factories " + endFact + (endFact != fact ? ", lost " + (fact - endFact) : "")
             + ". Missile bases " + endBases + (endBases != bases ? ", lost " + (bases - endBases) : "")
             + ". Planetary shield " + shield + ".";
    }
    /** Full spoken content of the overlay. */
    public String describe(MapOverlay o) {
        Empire pl = player();
        if (o instanceof MapOverlayColonizePrompt) {
            MapOverlayColonizePrompt c = (MapOverlayColonizePrompt) o;
            StarSystem sys = galaxy().system(c.sysId);
            return clean(text("MAIN_COLONIZE_TITLE", sysName(c.sysId))) + ". " + planetNotes(sys) + " "
                    + clean(text("MAIN_COLONIZE_PROMPT"));
        }
        if (o instanceof MapOverlayBombardPrompt) {
            MapOverlayBombardPrompt b = (MapOverlayBombardPrompt) o;
            if (b.bombarded)
                return clean(text("MAIN_BOMBARD_COMPLETE")) + ". "
                        + bombardFigures(b.pop, b.endPop, b.fact, b.endFact, b.bases, b.endBases, b.shield)
                        + (b.endPop == 0 ? " " + clean(text("MAIN_BOMBARD_DESTROYED")) : "");
            String s = clean(text("MAIN_BOMBARD_TITLE", sysName(b.sysId))) + ". ";
            if (b.transports > 0)
                s += clean(text("MAIN_BOMBARD_TROOPS", str(b.transports))) + ". ";
            s += bombardFigures(b.pop, b.pop, b.fact, b.fact, b.bases, b.bases, b.shield) + " ";
            return s + clean(text("MAIN_BOMBARD_PROMPT"));
        }
        if (o instanceof MapOverlayBombardedNotice) {
            MapOverlayBombardedNotice b = (MapOverlayBombardedNotice) o;
            String emp = b.fleet == null || b.fleet.empire() == null ? "aliens" : b.fleet.empire().raceName();
            return clean(text("MAIN_BOMBARDED_TITLE", sysName(b.sysId), emp)) + ". "
                    + bombardFigures(b.pop, b.endPop, b.fact, b.endFact, b.bases, b.endBases, b.shield)
                    + (b.endPop == 0 ? " " + clean(text("MAIN_BOMBARD_DESTROYED")) : "");
        }
        if (o instanceof MapOverlayShipCombatPrompt) {
            MapOverlayShipCombatPrompt c = (MapOverlayShipCombatPrompt) o;
            StarSystem sys = galaxy().system(c.sysId);
            Empire ai = c.mgr.results().aiEmpire();
            String title = ai == null ? text("SHIP_COMBAT_TITLE_MONSTER_DESC", c.mgr.results().aiRaceName())
                    : ai.replaceTokens(text("SHIP_COMBAT_TITLE_DESC"), "alien");
            boolean scouted = pl.sv.isScouted(sys.id);
            String where = scouted ? text("SHIP_COMBAT_TITLE_SYSTEM", sysName(sys.id)) : text("SHIP_COMBAT_TITLE_UNSCOUTED");
            return clean(title) + ". " + clean(where) + ". " + planetNotes(sys);
        }
        if (o instanceof MapOverlaySystemsScouted) {
            MapOverlaySystemsScouted s = (MapOverlaySystemsScouted) o;
            if (s.orderedSystems.isEmpty())
                return clean(text("MAIN_SCOUT_TITLE"));
            StarSystem sys = s.orderedSystems.get(Math.min(s.systemIndex, s.orderedSystems.size()-1));
            String how = "";
            if (s.scoutSystems.contains(sys)) how = text("MAIN_SCOUT_SUBTITLE_1");
            else if (s.astronomerSystems.contains(sys)) how = text("MAIN_SCOUT_SUBTITLE_2");
            else if (s.allySystems.contains(sys)) how = text("MAIN_SCOUT_SUBTITLE_3");
            return clean(text("MAIN_SCOUT_TITLE")) + ". System " + (s.systemIndex+1) + " of " + s.orderedSystems.size()
                    + ": " + sysName(sys.id) + ". " + clean(how) + ". " + planetNotes(sys);
        }
        if (o instanceof MapOverlayShipsConstructed) {
            MapOverlayShipsConstructed s = (MapOverlayShipsConstructed) o;
            StringBuilder sb = new StringBuilder(clean(text("MAIN_FLEET_PRODUCTION_TITLE"))).append(". ");
            for (ShipDesign d : s.designs) {
                Integer n = session().shipsConstructed().get(d);
                sb.append(n == null ? 0 : n).append(' ').append(d.name()).append(". ");
            }
            return sb.toString();
        }
        if (o instanceof MapOverlayAllocateSystems) {
            MapOverlayAllocateSystems s = (MapOverlayAllocateSystems) o;
            if (s.orderedSystems.isEmpty())
                return clean(text("MAIN_ALLOCATE_TITLE"));
            StarSystem sys = s.orderedSystems.get(Math.min(s.systemIndex, s.orderedSystems.size()-1));
            StringBuilder sb = new StringBuilder(clean(text("MAIN_ALLOCATE_TITLE"))).append(". ");
            sb.append(clean(text("MAIN_ALLOCATE_NOTICE_NUMBER", str(s.systemIndex+1), str(s.orderedSystems.size())))).append(". ");
            sb.append(sysName(sys.id)).append(". ");
            List<String> reasons = s.systemsToAllocate.get(sys);
            if (reasons != null)
                for (String r : reasons)
                    sb.append(clean(r)).append(' ');
            sb.append(clean(text("MAIN_ALLOCATE_CHANGE_SPENDING")));
            return sb.toString();
        }
        if (o instanceof MapOverlayEspionageMission) {
            MapOverlayEspionageMission m = (MapOverlayEspionageMission) o;
            Empire victim = galaxy().empire(m.empId());
            String s = clean(text("NOTICE_ESPIONAGE_TITLE")) + (victim == null ? "" : ", " + victim.raceName()) + ". "
                    + clean(text("NOTICE_ESPIONAGE_SUBTITLE")) + ". ";
            for (int i=0;i<6;i++)
                s += espionageLine(m, i) + ". ";
            return s + clean(text("NOTICE_ESPIONAGE_FOOTER"));
        }
        if (o instanceof MapOverlaySpies)
            return spyReport((MapOverlaySpies) o);
        if (o instanceof MapOverlayAdvice) {
            MapOverlayAdvice a = (MapOverlayAdvice) o;
            String title = text("MAIN_ADVISOR_TITLE", pl.raceName(), pl.leader().name());
            String desc;
            if (a.var1 == null) desc = text(a.textKey);
            else if (a.var2 == null) desc = text(a.textKey, a.var1);
            else if (a.var3 == null) desc = text(a.textKey, a.var1, a.var2);
            else desc = text(a.textKey, a.var1, a.var2, a.var3);
            desc = pl.replaceTokens(desc, "player");
            if (a.emp1 != null)
                desc = a.emp1.replaceTokens(desc, "alien");
            return clean(title) + ". " + clean(desc);
        }
        if (o instanceof MapOverlayMemoryLow)
            return clean(text("MAIN_MEMORY_LOW_TITLE")) + ". " + clean(text("MAIN_MEMORY_LOW_DESC")) + " "
                    + clean(text("MAIN_MEMORY_LOW_DESC_2")) + " " + clean(text("MAIN_MEMORY_LOW_DESC_3"));
        if (o instanceof MapOverlayJava32Bit)
            return clean(text("MAIN_JAVA_32BIT_TITLE")) + ". " + clean(text("MAIN_JAVA_32BIT_DESC")) + " "
                    + clean(text("MAIN_JAVA_32BIT_DESC_2")) + " " + clean(text("MAIN_JAVA_32BIT_DESC_3"));
        if (o instanceof MapOverlayAutosaveFailed)
            return clean(text("MAIN_AUTOSAVE_FAILED_TITLE")) + ". " + clean(text("MAIN_AUTOSAVE_FAILED_DESC")) + " "
                    + clean(text("MAIN_AUTOSAVE_FAILED_DESC_2", ((MapOverlayAutosaveFailed) o).errorMsg)) + " "
                    + clean(text("MAIN_AUTOSAVE_FAILED_DESC_3"));
        return "";
    }
    private String espionageLine(MapOverlayEspionageMission m, int i) {
        String cat = clean(text(TechCategory.id(i)));
        List<String> techs = m.mission().possibleTechs(TechCategory.id(i));
        if (techs.isEmpty())
            return cat + ": " + clean(text("NOTICE_ESPIONAGE_NO_TECH"));
        Tech choice = m.mission().techChoice(TechCategory.id(i));
        String s = (i+1) + ", " + cat + ": ";
        if (techs.size() > 1)
            s += clean(text("NOTICE_ESPIONAGE_MANY_TECHS", str(techs.size())))
                    + (choice != null ? ", will steal " + choice.name() : "");
        else
            s += tech(techs.get(0)).name();
        return s;
    }
    private String spyReport(MapOverlaySpies o) {
        Empire pl = player();
        Empire emp = o.selectedEmpire();
        StringBuilder sb = new StringBuilder(clean(text("NOTICE_SPIES_TITLE"))).append(". ");
        if (emp == null)
            return sb.append(clean(text("NOTICE_SPIES_NO_ACTIVITY"))).toString();
        sb.append(emp.name()).append(". ");
        EmpireView v = pl.viewForEmpire(emp.id);
        SpyReport rpt = v.spies().report();
        if (rpt.spiesLost() > 0) {
            String d = emp.replaceTokens(text("NOTICE_SPIES_LOST_DESC", str(rpt.spiesLost())), "alien");
            if (rpt.confessedMission() != null) {
                switch (rpt.confessedMission()) {
                    case SABOTAGE: d = d + " " + text("NOTICE_SPIES_LOST_CONFESSED"); break;
                    case ESPIONAGE: d = d + " " + text("NOTICE_SPIES_LOST_CONFESSED2"); break;
                    case HIDE: if (emp.leader().isXenophobic()) d = d + " " + text("NOTICE_SPIES_LOST_CONFESSED3"); break;
                    default: break;
                }
            }
            sb.append(clean(d)).append(' ');
        }
        if (rpt.spiesCaptured() > 0) {
            SpyReport theirs = v.otherView().spies().report();
            String d = emp.replaceTokens(text("NOTICE_SPIES_CAUGHT_DESC", str(rpt.spiesCaptured())), "alien");
            if (theirs.confessedMission() != null) {
                switch (theirs.confessedMission()) {
                    case SABOTAGE: d = d + " " + text("NOTICE_SPIES_CAUGHT_CONFESSED"); break;
                    case ESPIONAGE: d = d + " " + text("NOTICE_SPIES_CAUGHT_CONFESSED2"); break;
                    default: break;
                }
            }
            sb.append(clean(d)).append(' ');
        }
        if (rpt.sabotageCount() > 0) {
            String d = "";
            switch (rpt.sabotageMission) {
                case SabotageMission.BASES: d = text("NOTICE_SPIES_SABOTAGE_BASES", str(rpt.sabotageCount()), pl.sv.name(rpt.sabotageSystem)); break;
                case SabotageMission.FACTORIES: d = text("NOTICE_SPIES_SABOTAGE_FACTORIES", str(rpt.sabotageCount()), pl.sv.name(rpt.sabotageSystem)); break;
                case SabotageMission.REBELLION: d = text("NOTICE_SPIES_SABOTAGE_REBELS", str(rpt.sabotageCount()), pl.sv.name(rpt.sabotageSystem)); break;
                default: break;
            }
            sb.append(clean(d)).append(' ');
        }
        if (rpt.stolenTech() != null) {
            Tech t = tech(rpt.stolenTech());
            String d = emp.replaceTokens(text("NOTICE_SPIES_ESPIONAGE", t.name()), "alien");
            if (rpt.framedEmpire() != null)
                d = rpt.framedEmpire().replaceTokens(d + " " + text("NOTICE_SPIES_ESPIONAGE_FRAME"), "framed");
            sb.append(clean(d)).append(' ');
        }
        if (rpt.wasFramed())
            sb.append(clean(emp.replaceTokens(text("NOTICE_SPIES_FRAMED"), "alien"))).append(' ');
        if (!rpt.techsLearned().isEmpty()) {
            List<String> names = new ArrayList<>();
            for (String id : rpt.techsLearned())
                names.add(tech(id).name());
            Collections.sort(names);
            String list = names.get(0);
            for (int i=1;i<names.size();i++)
                list = text("NOTICE_SPIES_MULTIPLE_TECHS", list, names.get(i));
            sb.append(clean(emp.replaceTokens(text("NOTICE_SPIES_LEARNED_TECH", list), "alien"))).append(' ');
        }
        return sb.toString().trim();
    }
    /** Choices offered by the overlay, each mapped to the key its own handler uses. */
    public List<Option> options(MapOverlay o) {
        List<Option> opts = new ArrayList<>();
        if (o instanceof MapOverlayColonizePrompt) {
            opts.add(new Option(clean(text("MAIN_COLONIZE_YES")) + " (Y)", KeyEvent.VK_Y));
            opts.add(new Option(clean(text("MAIN_COLONIZE_NO")) + " (N)", KeyEvent.VK_N));
        }
        else if (o instanceof MapOverlayBombardPrompt) {
            if (((MapOverlayBombardPrompt) o).bombarded)
                opts.add(new Option("Continue", KeyEvent.VK_ESCAPE));
            else {
                opts.add(new Option(clean(text("MAIN_BOMBARD_YES")) + " (Y)", KeyEvent.VK_Y));
                opts.add(new Option(clean(text("MAIN_BOMBARD_NO")) + " (N)", KeyEvent.VK_N));
            }
        }
        else if (o instanceof MapOverlayShipCombatPrompt) {
            MapOverlayShipCombatPrompt c = (MapOverlayShipCombatPrompt) o;
            opts.add(new Option(clean(text("SHIP_COMBAT_ENTER_BATTLE")) + " (E)", KeyEvent.VK_E));
            if (c.mgr.results().aiEmpire() != null) {
                opts.add(new Option(clean(text("SHIP_COMBAT_AUTO_RESOLVE")) + " (A)", KeyEvent.VK_A));
                opts.add(new Option(clean(text("SHIP_COMBAT_RETREAT_ALL")) + " (R)", KeyEvent.VK_R));
            }
        }
        else if (o instanceof MapOverlaySystemsScouted || o instanceof MapOverlayAllocateSystems) {
            opts.add(new Option("Next system (N)", KeyEvent.VK_N));
            opts.add(new Option("Previous system (P)", KeyEvent.VK_P));
            opts.add(new Option("Continue (C)", KeyEvent.VK_C));
        }
        else if (o instanceof MapOverlayEspionageMission) {
            MapOverlayEspionageMission m = (MapOverlayEspionageMission) o;
            for (int i=0;i<6;i++) {
                if (m.canSelect(i))
                    opts.add(new Option("Steal " + espionageLine(m, i), KeyEvent.VK_1 + i));
            }
        }
        else if (o instanceof MapOverlaySpies) {
            MapOverlaySpies s = (MapOverlaySpies) o;
            if (s.empireCount() > 1)
                opts.add(new Option("Next empire (Tab)", KeyEvent.VK_TAB));
            if (s.selectedEmpire() != null) {
                opts.add(new Option("Manage spies (M)", KeyEvent.VK_M));
                if (player().diplomatAI().canThreaten(s.selectedEmpire()))
                    opts.add(new Option("Threaten (T)", KeyEvent.VK_T));
            }
            opts.add(new Option("Close (C)", KeyEvent.VK_C));
        }
        else if (o instanceof MapOverlayMemoryLow) {
            opts.add(new Option("Skip (Escape)", KeyEvent.VK_ESCAPE));
        }
        else if (o instanceof MapOverlayNone) {
            // plain map: nothing
        }
        else {
            opts.add(new Option("Continue", KeyEvent.VK_ESCAPE));
        }
        return opts;
    }
    /** Carry out an option by giving its key to the overlay, as if typed. */
    public void choose(MainUI ui, Option opt) {
        KeyEvent e = new KeyEvent(ui, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), opt.modifiers,
                opt.keyCode, KeyEvent.CHAR_UNDEFINED);
        ui.keyPressed(e);
    }
}
