/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.screens;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import rotp.model.empires.Empire;
import rotp.model.tech.Tech;
import rotp.model.tech.TechCategory;
import rotp.ui.access.AccessItem;
import rotp.ui.access.AccessList;
import rotp.ui.access.AccessScreen;
import rotp.ui.access.Fmt;
import rotp.ui.access.game.GameKeys;
import rotp.ui.tech.DiscoverTechUI;
import rotp.ui.tech.SelectNewTechUI;
import static rotp.ui.access.screens.Bases.BASE;

/** Screens shown when research completes. */
public final class TechScreens {
    private TechScreens() { }

    /** Choose the next technology to research in a category. */
    public static class SelectNewTech extends AccessScreen {
        private final SelectNewTechUI ui;
        public SelectNewTech(SelectNewTechUI ui) {
            this.ui = ui;
            list = new AccessList("", this::items);
            list.announcePosition(true);
        }
        @Override
        public String name() { return "Choose new research"; }
        @Override
        public String summary() {
            TechCategory c = ui.category();
            String title = c == null ? "" : Fmt.clean(BASE.player().replaceTokens(BASE.text(c.researchKey()), "player"));
            String change = ui.availableTechs().size() > 1 ? " " + BASE.text("TECH_CAN_CHANGE") : "";
            return Fmt.clean(title + change) + " " + list.currentSpoken();
        }
        static String techLine(TechCategory c, Tech t) {
            return t.name() + ", " + BASE.text("TECH_CHOOSE_RESEARCH_COST", BASE.shortFmt(c.costForTech(t)));
        }
        static String techDetail(TechCategory c, Tech t) {
            Empire pl = BASE.player();
            String d = t.detail();
            if (t.quintile() == c.maxResearchableQuintile())
                d = d + " " + BASE.text("TECH_TOP_TIER_DETAIL");
            if (t.isObsolete(pl))
                d = d + " " + BASE.text("TECH_OBSOLETE_DETAIL");
            return Fmt.clean(d);
        }
        private List<AccessItem> items() {
            List<AccessItem> items = new ArrayList<>();
            TechCategory c = ui.category();
            if (c == null || ui.finished())
                return items;
            for (String id : ui.availableTechs()) {
                Tech t = BASE.tech(id);
                items.add(AccessItem.of(() -> techLine(c, t))
                    .detail(() -> techDetail(c, t))
                    .onActivate(() -> {
                        speak("Researching " + t.name() + ".");
                        ui.selectTech(id);
                    }));
            }
            return items;
        }
        @Override
        public Object stateKey() { return ui.category() == null ? null : ui.category().index() + "/" + ui.finished(); }
        @Override
        public void onStateChanged() {
            list.refresh();
            list.index(0);
            if (!ui.finished())
                announce();
        }
        @Override
        public List<String> actions() {
            List<String> a = super.actions();
            a.add("F8: description of the selected technology");
            a.add("Enter: research the selected technology");
            return a;
        }
    }

    /** A technology was discovered, traded, plundered or stolen; may ask a follow-up question. */
    public static class DiscoverTech extends AccessScreen {
        private final DiscoverTechUI ui;
        public DiscoverTech(DiscoverTechUI ui) {
            this.ui = ui;
            list = new AccessList("", this::items);
        }
        @Override
        public String name() { return Fmt.clean(ui.accessTitle()); }
        @Override
        public String summary() {
            Tech t = ui.accessTech();
            switch (ui.accessMode()) {
                case DiscoverTechUI.ACCESS_REALLOCATE:
                    return Fmt.clean(BASE.text(t.followup().toString())) + " " + list.currentSpoken();
                case DiscoverTechUI.ACCESS_FRAME_EMPIRE:
                    return Fmt.clean(BASE.text("NOTICE_ESPIONAGE_FRAME_TITLE") + " " + BASE.text("NOTICE_ESPIONAGE_FRAME_SUBTITLE")) + " " + list.currentSpoken();
                case DiscoverTechUI.ACCESS_COMPLETED:
                    return completionText() + " Press Enter to continue.";
                default:
                    return t == null ? "" : Fmt.clean(t.name() + ". " + t.detail()) + " Press Enter to continue.";
            }
        }
        private String completionText() {
            Tech t = ui.accessTech();
            String detail;
            if (BASE.player().tech().researchCompleted())
                return Fmt.clean(BASE.text("TECH_COMPLETED_TITLE") + " " + BASE.text("TECH_COMPLETED_ALL"));
            String[] keys = { "TECH_COMPLETED_COMPUTER", "TECH_COMPLETED_CONSTRUCTION", "TECH_COMPLETED_FORCE_FIELD",
                    "TECH_COMPLETED_PLANETOLOGY", "TECH_COMPLETED_PROPULSION", "TECH_COMPLETED_WEAPON" };
            int i = t.cat.index();
            detail = i >= 0 && i < keys.length ? BASE.text(keys[i]) : "";
            return Fmt.clean(BASE.text("TECH_COMPLETED_TITLE") + " " + detail + " " + BASE.text("TECH_COMPLETED_VERIFY"));
        }
        private AccessItem key(String label, int code) {
            return AccessItem.of(label).onActivate(() -> {
                if (ui.stillFading())
                    speak("Please wait a moment and try again.");
                else
                    GameKeys.press(code);
            });
        }
        private List<AccessItem> items() {
            List<AccessItem> items = new ArrayList<>();
            Tech t = ui.accessTech();
            switch (ui.accessMode()) {
                case DiscoverTechUI.ACCESS_REALLOCATE: {
                    int amt = (int) (t.baseReallocateAmount()*100);
                    items.add(key("1: " + BASE.text("TECH_ALLOCATE_NO"), KeyEvent.VK_1));
                    items.add(key("2: " + BASE.text("TECH_ALLOCATE_PCT", BASE.str(amt)), KeyEvent.VK_2));
                    items.add(key("3: " + BASE.text("TECH_ALLOCATE_PCT", BASE.str(2*amt)), KeyEvent.VK_3));
                    items.add(key("4: " + BASE.text("TECH_ALLOCATE_PCT", BASE.str(3*amt)), KeyEvent.VK_4));
                    break;
                }
                case DiscoverTechUI.ACCESS_FRAME_EMPIRE: {
                    Empire e1 = ui.accessFrameEmpire(1);
                    Empire e2 = ui.accessFrameEmpire(2);
                    if (e1 != null)
                        items.add(key("1: frame " + e1.name(), KeyEvent.VK_1));
                    if (e2 != null)
                        items.add(key("2: frame " + e2.name(), KeyEvent.VK_2));
                    break;
                }
                default:
                    if (t != null)
                        items.add(AccessItem.of(Fmt.clean(t.name() + ". " + t.detail())));
                    items.add(key("Continue", KeyEvent.VK_SPACE));
            }
            return items;
        }
        @Override
        public Object stateKey() { return ui.accessMode() + "/" + ui.accessTitle() + "/" + ui.accessTech(); }
        @Override
        public void onStateChanged() {
            list.refresh();
            list.index(0);
            announce();
        }
        @Override
        public void onShow() {
            super.onShow();
            list.index(ui.accessMode() == DiscoverTechUI.ACCESS_SHOW_TECH || ui.accessMode() == DiscoverTechUI.ACCESS_COMPLETED ? list.size()-1 : 0);
        }
    }
}
