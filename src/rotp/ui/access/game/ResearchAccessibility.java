/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.game;

import java.util.ArrayList;
import java.util.List;
import rotp.model.empires.Empire;
import rotp.model.tech.Tech;
import rotp.model.tech.TechCategory;
import rotp.model.tech.TechTree;
import rotp.ui.RotPUI;
import rotp.ui.access.AccessItem;
import rotp.ui.access.AccessMenu;
import rotp.ui.access.AccessScreen;
import rotp.ui.access.Command;
import rotp.ui.access.Fmt;
import rotp.ui.tech.AllocateTechUI;
import static rotp.ui.access.game.G.g;

/**
 * The research screen: one list entry per technology category with its
 * share of the research budget (Left/Right), its lock (Space) and the
 * technology being researched (Enter opens the technology tree of the
 * category to browse and choose).
 */
public class ResearchAccessibility extends AccessScreen {
    private final AllocateTechUI ui;

    public ResearchAccessibility(AllocateTechUI ui) {
        this.ui = ui;
        list = new rotp.ui.access.AccessList("Categories", this::items);
    }
    @Override
    public String name() { return "Research"; }
    @Override
    public String summary() {
        return "Total " + Fmt.integer(totalRP()) + " research points per turn. " + list.introduction();
    }
    @Override
    public List<String> actions() {
        List<String> a = super.actions();
        a.add("Space: lock or unlock the category");
        a.add("Enter on a category: browse its technologies and choose what to research");
        a.add("Escape: return to the galaxy map");
        a.add("Equals: equalize all categories");
        return a;
    }
    static float totalRP() {
        try { return RotPUI.instance().techUI().totalPlanetaryResearch(); }
        catch (Throwable t) { return g.player().totalPlanetaryResearch(); }
    }
    static TechCategory cat(int i) { return g.player().tech().category(i); }

    public static String categoryName(TechCategory c) { return Fmt.clean(g.text(TechCategory.id(c.index()))); }

    /** Cost text as the research screen shows it. */
    public static String costText(TechCategory cat, Tech tech) {
        if (tech == null)
            return "";
        float costRP = cat.costForTech(tech);
        float chance = 1;
        if (cat.currentTech() != null && cat.currentTech().equals(tech.id())) {
            costRP -= cat.totalBC();
            chance = cat.upcomingDiscoveryChance();
        }
        int cost = Math.max(0, (int) Math.ceil(costRP));
        if (chance > 1)
            return (int) (100 * (chance - 1)) + " percent chance of discovery each turn";
        return cost + " research points remaining";
    }
    public static String categoryLine(TechCategory c) {
        StringBuilder sb = new StringBuilder(categoryName(c));
        sb.append(' ').append(Math.round(c.allocationPct() * 100)).append(" percent");
        if (c.locked() && !c.researchCompleted())
            sb.append(", locked");
        if (c.researchCompleted())
            sb.append(", research completed");
        else {
            Tech t = g.tech(c.currentTech());
            if (t == null)
                sb.append(", nothing being researched");
            else
                sb.append(", researching ").append(t.name()).append(", ").append(costText(c, t));
        }
        return sb.toString();
    }
    public static String categoryDetail(TechCategory c) {
        List<String> p = new ArrayList<>();
        p.add(categoryLine(c));
        try {
            p.add(Fmt.clean(c.techDescription1(true)) + " " + Fmt.clean(c.techDescription1(false)));
            String k2 = c.techDescription2(true);
            if (k2 != null && !k2.isEmpty())
                p.add(Fmt.clean(k2) + " " + Fmt.clean(c.techDescription2(false)));
        }
        catch (Throwable t) { }
        p.add(Fmt.plural(c.knownTechs().size(), "technology", "technologies") + " known");
        Tech t = g.tech(c.currentTech());
        if (t != null)
            p.add(t.name() + ": " + Fmt.clean(t.detail()));
        return Fmt.sentences(p);
    }
    private List<AccessItem> items() {
        List<AccessItem> items = new ArrayList<>();
        for (int i=0;i<TechTree.NUM_CATEGORIES;i++) {
            final int n = i;
            items.add(AccessItem.of(() -> categoryLine(cat(n)))
                .onAdjust(d -> { if (d > 0) ui.increment(n, true); else ui.decrement(n, true); })
                .onToggle(() -> ui.toggleCategoryLock(n))
                .onActivate(() -> openTree(n))
                .detail(() -> categoryDetail(cat(n))));
        }
        items.add(AccessItem.of("Equalize all categories").onActivate(() -> {
            ui.equalize();
            speak("Allocations equalized.");
        }).detail(() -> Fmt.clean(g.text("TECH_EMPIRE_BALANCED_DESC"))));
        items.add(AccessItem.of(() -> "Send excess colony spending to research: "
                + (g.player().divertColonyExcessToResearch() ? "on" : "off"))
            .onToggle(ui::toggleOverflowSpending)
            .onActivate(() -> { ui.toggleOverflowSpending(); speak(g.player().divertColonyExcessToResearch() ? "on" : "off"); }));
        return items;
    }
    @Override
    public boolean handleCommand(Command c, java.awt.event.KeyEvent e) {
        if (c == Command.NAV_TOGGLE) {
            list.refresh();
            rotp.ui.access.AccessItem it = list.current();
            if (it != null && it.canToggle()) {
                it.toggle();
                speak(it.label());
                return true;
            }
        }
        return super.handleCommand(c, e);
    }
    /** The locked tier after the last one shown, as the research screen draws it (AllocateTechUI.drawUnknownTechTier). */
    static String nextTierText(TechCategory cat) {
        int maxQ = cat.maxResearchableQuintile();
        if (cat.currentTech() == null)
            maxQ--;
        String desc;
        if (cat.currentTech() == null)
            desc = g.text("TECH_FIRST_TIER_DESC");
        else if (maxQ < 10)
            desc = g.text("TECH_NEXT_TIER_DESC");
        else
            desc = g.text("TECH_FUTURE_TIER_DESC");
        return "Next tier, levels " + (5 * maxQ + 1) + " to " + (5 * maxQ + 5) + ": " + Fmt.clean(g.text("TECH_NEXT_TIER_TITLE")) + " " + Fmt.clean(desc);
    }
    /** Technology tree of one category, as shown by the research screen. */
    public static List<Tech> treeTechs(TechCategory cat) {
        List<Tech> result = new ArrayList<>();
        int maxQ = cat.maxResearchableQuintile();
        if (cat.currentTech() == null)
            maxQ--;
        int maxLvl = maxQ * 5;
        List<String> ids = new ArrayList<>(cat.possibleTechs());
        for (String id : cat.knownTechs()) {
            Tech t = g.tech(id);
            if (t != null && !t.free)
                ids.add(id);
        }
        // tiers 0..maxQ-1 are drawn, i.e. levels 1..5*maxQ; the top
        // researchable tier is shown only as "unknown"
        Tech[] byLevel = new Tech[Math.max(0, maxLvl) + 1];
        for (String id : ids) {
            Tech t = g.tech(id);
            if (t != null && t.level() > 0 && t.level() <= maxLvl)
                byLevel[t.level()] = t;
        }
        for (int lvl = 1; lvl < byLevel.length; lvl++)
            if (byLevel[lvl] != null)
                result.add(byLevel[lvl]);
        return result;
    }
    private void openTree(int catNum) {
        TechCategory cat = cat(catNum);
        Empire p = g.player();
        AccessMenu m = new AccessMenu(categoryName(cat) + " technologies", () -> {
            List<AccessItem> items = new ArrayList<>();
            boolean newResearch = cat.researchStarted();
            for (Tech t : treeTechs(cat)) {
                items.add(AccessItem.of(() -> {
                        boolean known = cat.knownTechs().contains(t.id());
                        boolean current = t.id().equals(cat.currentTech());
                        String state = known ? "known" : current ? "researching now, " + costText(cat, t)
                                : "not known, " + costText(cat, t);
                        return t.name() + ", level " + t.level() + ", " + state;
                    })
                                        .onActivate(() -> {
                        boolean known = cat.knownTechs().contains(t.id());
                        if (known) { speak(t.name() + " is already known."); return; }
                        if (t.id().equals(cat.currentTech())) { speak("Already researching " + t.name() + "."); return; }
                        if (!newResearch) { speak("Research in this category has not started; you cannot choose yet."); return; }
                        ui.selectTechForResearch(catNum, t.id());
                        speak("Now researching " + t.name() + ".");
                    })
                    .detail(() -> t.name() + ". " + Fmt.clean(t.detail()) + (t.isObsolete(p) ? " Obsolete." : "")));
            }
            if (items.isEmpty())
                items.add(AccessItem.of("No technologies available in this category."));
            items.add(AccessItem.of(() -> nextTierText(cat)));
            return items;
        });
        // start on the tech currently researched
        m.list().refresh();
        List<AccessItem> its = m.list().items();
        for (int i=0;i<its.size();i++) {
            if (its.get(i).label().contains("researching now")) {
                m.list().index(i);
                break;
            }
        }
        manager().openMenu(m);
    }
}
