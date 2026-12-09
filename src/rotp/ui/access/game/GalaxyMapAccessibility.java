/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.game;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import rotp.model.Sprite;
import rotp.model.empires.Empire;
import rotp.model.galaxy.ShipFleet;
import rotp.model.galaxy.StarSystem;
import rotp.model.galaxy.Transport;
import rotp.ui.access.AccessItem;
import rotp.ui.access.AccessList;
import rotp.ui.access.AccessMenu;
import rotp.ui.access.AccessScreen;
import rotp.ui.access.Command;
import rotp.ui.access.Fmt;
import rotp.ui.main.MainUI;
import rotp.ui.main.overlay.MapOverlay;
import rotp.ui.main.overlay.MapOverlayAllocateSystems;
import rotp.ui.main.overlay.OverlayAccess;
import static rotp.ui.access.game.G.g;

/**
 * The galaxy map. On the plain map the player browses filtered lists of
 * star systems and fleets (Page Up / Page Down switch the list, arrows
 * move, Enter opens the actions of the item). A virtual grid cursor
 * (Ctrl+arrows) walks the map sector by sector. When the game shows a
 * prompt or notice on top of the map (combat, colonization, ships built,
 * spy reports...), the screen reads it and lists its choices; the game's
 * own letter keys keep working.
 */
public class GalaxyMapAccessibility extends AccessScreen {
    private final MainUI ui;

    enum View {
        ALL("All systems"), COLONIES("Your colonies"), TARGETS("Colonization targets"),
        UNEXPLORED("Unexplored systems"), UNCOLONIZED("Uncolonized systems"),
        ENEMY("Enemy colonies, at war"), ALLIED("Allied colonies"), ALIEN("Other alien colonies"),
        FLEETS("Your fleets"), ALIEN_FLEETS("Alien fleets and transports"), ALERTS("Alerts");
        final String title;
        View(String t) { title = t; }
    }
    private int view = 0;
    private final int[] viewIndex = new int[View.values().length];
    private AccessList promptList;
    private float gridX = -1, gridY = -1;

    public GalaxyMapAccessibility(MainUI ui) {
        this.ui = ui;
        list = new AccessList(View.ALL.title, this::viewItems);
        promptList = new AccessList("Choices", this::promptItems);
        promptList.announcePosition(true);
    }

    // ------------------------------------------------------------------
    // mode
    // ------------------------------------------------------------------
    MapOverlay overlay() {
        try { return ui.overlay(); } catch (Throwable t) { return null; }
    }
    boolean prompt() {
        return OverlayAccess.instance.isPrompt(overlay());
    }
    /** True when no prompt is shown over the map. */
    public boolean isPlainMap() { return !prompt(); }
    @Override
    public boolean quietDuringTurn() { return isPlainMap(); }
    private AccessList activeList() { return prompt() ? promptList : list; }

    @Override
    public String name() {
        if (prompt())
            return OverlayAccess.instance.title(overlay());
        return "Galaxy map";
    }
    @Override
    public String summary() {
        if (prompt()) {
            promptList.refresh();
            promptList.index(0);
            return OverlayAccess.instance.describe(overlay()) + " " + promptList.introduction();
        }
        list.refresh();
        String s = "Year " + g.galaxy().currentYear() + ". " + currentView().title + ", " + Fmt.plural(list.size(), "item") + ". ";
        if (!list.isEmpty())
            s += list.currentSpoken();
        if (g.session().performingTurn())
            s = "Turn in progress. " + s;
        return s;
    }
    @Override
    public String selection() { return activeList().currentSpoken(); }
    @Override
    public String context() {
        AccessItem it = activeList().current();
        if (it == null)
            return prompt() ? OverlayAccess.instance.describe(overlay()) : "Nothing selected.";
        String d = it.detail();
        return d.isEmpty() ? it.label() : d;
    }
    @Override
    public Object stateKey() {
        if (prompt())
            return OverlayAccess.instance.stateKey(overlay());
        return "map";
    }
    @Override
    public void onStateChanged() {
        promptList.index(0);
        announce();
    }
    @Override
    public void onShow() {
        list.title(currentView().title);
        list.refresh();
        promptList.refresh();
    }
    @Override
    public List<String> actions() {
        List<String> a = new ArrayList<>();
        if (prompt()) {
            a.add("Up and Down arrows: move through the choices");
            a.add("Enter: choose");
            a.add("The game's own letter keys also work, for example Y and N");
            return a;
        }
        a.add("Page Up and Page Down: switch list. Lists are: all systems, your colonies, colonization targets, unexplored, uncolonized, enemy colonies, allied colonies, other alien colonies, your fleets, alien fleets, alerts");
        a.add("Up and Down arrows: move through the list, Home and End: first and last");
        a.add("Enter: actions for the selected system or fleet");
        a.add("F8: full details of the selection");
        a.add("Control plus arrows: move the grid cursor across the map; Control plus Home: grid cursor to your capital");
        a.add("Control plus Shift plus F: find a system by name");
        a.add("Control plus Shift plus C: colonies summary; R: research summary; L: fleets summary; E: empires summary");
        a.add("Game keys: N ends the turn; C colonies screen; T research; D ship design; F fleets; S systems; R races and diplomacy; G game menu; Escape game menu");
        return a;
    }

    // ------------------------------------------------------------------
    // lists
    // ------------------------------------------------------------------
    View currentView() { return View.values()[view]; }

    static Empire pl() { return g.player(); }
    static List<StarSystem> allSystems() {
        List<StarSystem> r = new ArrayList<>();
        int n = g.galaxy().numStarSystems();
        for (int i=0;i<n;i++)
            r.add(g.galaxy().system(i));
        return r;
    }
    static Comparator<StarSystem> byDistance() {
        return (a, b) -> Float.compare(pl().sv.distance(a.id), pl().sv.distance(b.id));
    }
    static Comparator<StarSystem> byName() {
        return (a, b) -> {
            String na = pl().sv.name(a.id), nb = pl().sv.name(b.id);
            boolean ea = na == null || na.isEmpty(), eb = nb == null || nb.isEmpty();
            if (ea != eb)
                return ea ? 1 : -1;
            if (ea)
                return Float.compare(pl().sv.distance(a.id), pl().sv.distance(b.id));
            return na.compareToIgnoreCase(nb);
        };
    }
    List<StarSystem> systemsFor(View v) {
        List<StarSystem> r = new ArrayList<>();
        Empire p = pl();
        switch (v) {
            case ALL:
                r = allSystems();
                r.sort(byName());
                return r;
            case COLONIES:
                return new ArrayList<>(p.orderedColonies());
            case ALERTS:
                for (StarSystem s : allSystems())
                    if (p.sv.view(s.id) != null && p.sv.view(s.id).isAlert())
                        r.add(s);
                try {
                    for (StarSystem s : p.orderedUnderAttackSystems(true, true))
                        if (!r.contains(s))
                            r.add(s);
                }
                catch (Throwable t) { }
                return r;
            default:
                break;
        }
        for (StarSystem s : allSystems()) {
            StarSystemAccessibility.Category c = StarSystemAccessibility.category(s);
            boolean add;
            switch (v) {
                case TARGETS:     add = StarSystemAccessibility.isColonizationTarget(s); break;
                case UNEXPLORED:  add = c == StarSystemAccessibility.Category.UNEXPLORED; break;
                case UNCOLONIZED: add = c == StarSystemAccessibility.Category.UNCOLONIZED || c == StarSystemAccessibility.Category.ABANDONED; break;
                case ENEMY:       add = c == StarSystemAccessibility.Category.AT_WAR; break;
                case ALLIED:      add = c == StarSystemAccessibility.Category.ALLIED; break;
                case ALIEN:       add = c == StarSystemAccessibility.Category.NEUTRAL || c == StarSystemAccessibility.Category.PACT; break;
                default:          add = false;
            }
            if (add)
                r.add(s);
        }
        r.sort(byDistance());
        return r;
    }
    List<Object> alienFleets() {
        List<Object> r = new ArrayList<>();
        Empire p = pl();
        for (rotp.model.galaxy.Ship sh : new ArrayList<>(p.visibleShips())) {
            if (sh instanceof ShipFleet) {
                ShipFleet fl = (ShipFleet) sh;
                if (fl.empire() != p && fl.isActive() && fl.visibleTo(p))
                    r.add(fl);
            }
            else if (sh instanceof Transport) {
                Transport tr = (Transport) sh;
                if (tr.empire() != p && tr.size() != 0)
                    r.add(tr);
            }
        }
        return r;
    }
    private List<AccessItem> viewItems() {
        List<AccessItem> items = new ArrayList<>();
        if (!GameStatusAccessibility.gameRunning())
            return items;
        View v = currentView();
        if (v == View.FLEETS) {
            for (ShipFleet fl : pl().orderedFleets())
                items.add(fleetItem(fl));
            return items;
        }
        if (v == View.ALIEN_FLEETS) {
            for (Object o : alienFleets()) {
                if (o instanceof ShipFleet)
                    items.add(fleetItem((ShipFleet) o));
                else {
                    Transport tr = (Transport) o;
                    items.add(AccessItem.of(() -> FleetAccessibility.transport(tr)).data(tr)
                        .detail(() -> FleetAccessibility.transport(tr)));
                }
            }
            return items;
        }
        for (StarSystem s : systemsFor(v))
            items.add(systemItem(s));
        return items;
    }
    AccessItem systemItem(StarSystem s) {
        return AccessItem.of(() -> StarSystemAccessibility.shortLine(s, g.galaxy() != null && rotp.ui.access.AccessibilityManager.instance().settings().readCoordinates))
            .data(s)
            .detail(() -> StarSystemAccessibility.full(s))
            .onActivate(() -> openSystemMenu(s));
    }
    AccessItem fleetItem(ShipFleet fl) {
        return AccessItem.of(() -> FleetAccessibility.brief(fl))
            .data(fl)
            .detail(() -> FleetAccessibility.full(fl))
            .onActivate(() -> {
                if (fl.empire() == pl())
                    FleetActions.openFleetMenu(this, fl);
                else
                    speakForced(FleetAccessibility.full(fl));
            });
    }
    private List<AccessItem> promptItems() {
        List<AccessItem> items = new ArrayList<>();
        MapOverlay o = overlay();
        if (!OverlayAccess.instance.isPrompt(o))
            return items;
        for (OverlayAccess.Option opt : OverlayAccess.instance.options(o)) {
            items.add(AccessItem.of(opt.label).onActivate(() -> {
                OverlayAccess.instance.choose(ui, opt);
                // the content may change without a screen switch
                rotp.ui.access.AccessibilityManager.instance().tick();
            }));
        }
        if (o instanceof MapOverlayAllocateSystems) {
            Sprite spr = ui.clickedSprite();
            if (spr instanceof StarSystem) {
                StarSystem s = (StarSystem) spr;
                items.addAll(PlanetAccessibility.colonyItems(s));
            }
        }
        items.add(AccessItem.of("Read the notice again").onActivate(() -> speakForced(OverlayAccess.instance.describe(overlay()))));
        return items;
    }
    static void speakForced(String s) { speech().force(s); }

    // ------------------------------------------------------------------
    // selection on the visual map (keeps sighted helpers in sync)
    // ------------------------------------------------------------------
    void selectOnMap(Object o) {
        try {
            if (o instanceof StarSystem) {
                StarSystem s = (StarSystem) o;
                ui.hoveringOverSprite(s);
                ui.clickedSprite(s);
                ui.map().recenterMapOn(s);
            }
            else if (o instanceof ShipFleet) {
                ShipFleet fl = (ShipFleet) o;
                ui.map().recenterMapOn(fl);
                ui.hoveringOverSprite(fl);
            }
            ui.repaint();
        }
        catch (Throwable t) { }
    }

    // ------------------------------------------------------------------
    // commands
    // ------------------------------------------------------------------
    @Override
    public boolean handleCommand(Command c, KeyEvent e) {
        if (prompt()) {
            switch (c) {
                case NAV_NEXT: case NAV_PREV: case NAV_FIRST: case NAV_LAST:
                case NAV_ACTIVATE: case NAV_INCREASE: case NAV_DECREASE: case NAV_TOGGLE:
                    promptList.refresh();
                    if ((c == Command.NAV_INCREASE || c == Command.NAV_DECREASE || c == Command.NAV_TOGGLE)
                            && (promptList.current() == null || (!promptList.current().canAdjust() && !promptList.current().canToggle())))
                        return false;
                    return promptList.handle(c);
                default:
                    return false;
            }
        }
        if (g.session().performingTurn()) {
            // the map ignores input during turn processing; let summaries work
            switch (c) {
                case MAP_COLONY_SUMMARY:   speakForced(GameStatusAccessibility.colonySummary()); return true;
                case MAP_RESEARCH_SUMMARY: speakForced(GameStatusAccessibility.researchSummary()); return true;
                case MAP_FLEET_SUMMARY:    speakForced(GameStatusAccessibility.fleetSummary()); return true;
                case MAP_EMPIRES_SUMMARY:  speakForced(GameStatusAccessibility.empiresSummary()); return true;
                case MAP_FINANCE_SUMMARY:  speakForced(FinanceAccessibility.report()); return true;
                case NAV_NEXT: case NAV_PREV:
                    speak("Turn in progress, please wait.");
                    return true;
                default:
                    return false;
            }
        }
        switch (c) {
            case NAV_NEXT_GROUP:
            case NAV_PREV_GROUP: {
                viewIndex[view] = list.index();
                int n = View.values().length;
                view = (view + (c == Command.NAV_NEXT_GROUP ? 1 : n - 1)) % n;
                list.title(currentView().title);
                list.refresh();
                list.index(viewIndex[view]);
                String s = currentView().title + ", " + Fmt.plural(list.size(), "item");
                if (!list.isEmpty())
                    s += ". " + list.currentSpoken();
                speak(s);
                if (list.current() != null)
                    selectOnMap(list.current().data());
                return true;
            }
            case NAV_NEXT: case NAV_PREV: case NAV_FIRST: case NAV_LAST: {
                list.refresh();
                boolean r = list.handle(c);
                if (list.current() != null)
                    selectOnMap(list.current().data());
                return r;
            }
            case NAV_ACTIVATE: {
                list.refresh();
                return list.handle(c);
            }
            case MAP_SEARCH:
                search();
                return true;
            case MAP_GRID_UP:    moveGrid(0, -1); return true;
            case MAP_GRID_DOWN:  moveGrid(0, 1);  return true;
            case MAP_GRID_LEFT:  moveGrid(-1, 0); return true;
            case MAP_GRID_RIGHT: moveGrid(1, 0);  return true;
            case COMBAT_CURSOR_HOME: gridHome(); return true;
            case MAP_COLONY_SUMMARY:   speakForced(GameStatusAccessibility.colonySummary()); return true;
            case MAP_RESEARCH_SUMMARY: speakForced(GameStatusAccessibility.researchSummary()); return true;
            case MAP_FLEET_SUMMARY:    speakForced(GameStatusAccessibility.fleetSummary()); return true;
            case MAP_EMPIRES_SUMMARY:  speakForced(GameStatusAccessibility.empiresSummary()); return true;
                case MAP_FINANCE_SUMMARY:  speakForced(FinanceAccessibility.report()); return true;
            default:
                return false;
        }
    }
    @Override
    public void afterGameKey(KeyEvent e) {
        // the game's own system cycling keys (Shift+F2/F3 etc.) change the selection
        Sprite s = null;
        try { s = ui.clickedSprite(); } catch (Throwable t) { }
        if (s != lastClicked && s instanceof StarSystem && !prompt()) {
            speak(StarSystemAccessibility.shortLine((StarSystem) s, false));
        }
        lastClicked = s;
    }
    private Sprite lastClicked;

    // ------------------------------------------------------------------
    // search
    // ------------------------------------------------------------------
    private void search() {
        manager().startTextInput("Find system by name", "", text -> {
            if (text.isEmpty()) {
                speak("Search cancelled.");
                return;
            }
            String q = text.toLowerCase();
            List<StarSystem> found = new ArrayList<>();
            for (StarSystem s : allSystems()) {
                String n = pl().sv.name(s.id);
                if (n != null && n.toLowerCase().contains(q))
                    found.add(s);
            }
            found.sort(byName());
            if (found.isEmpty())
                speak("No system named " + text + ".");
            else if (found.size() == 1)
                jumpToSystem(found.get(0));
            else {
                AccessMenu m = new AccessMenu(found.size() + " systems found", () -> {
                    List<AccessItem> items = new ArrayList<>();
                    for (StarSystem s : found)
                        items.add(AccessItem.of(() -> StarSystemAccessibility.shortLine(s, false))
                            .detail(() -> StarSystemAccessibility.full(s))
                            .onActivate(() -> jumpToSystem(s)));
                    return items;
                }).closeOnActivate(true);
                manager().openMenu(m);
            }
        }, null);
    }
    /** Select a system in the "all systems" list and on the map. */
    void jumpToSystem(StarSystem s) {
        viewIndex[view] = list.index();
        view = View.ALL.ordinal();
        list.title(currentView().title);
        list.refresh();
        for (int i=0;i<list.size();i++) {
            if (list.items().get(i).data() == s) {
                list.index(i);
                break;
            }
        }
        selectOnMap(s);
        gridX = s.x();
        gridY = s.y();
        speak(StarSystemAccessibility.shortLine(s, true));
    }

    // ------------------------------------------------------------------
    // grid cursor
    // ------------------------------------------------------------------
    float sectorSize() {
        int w = Math.max(g.galaxy().width(), g.galaxy().height());
        return Math.max(4, Math.round(w / 12f));
    }
    private void gridHome() {
        StarSystem cap = g.galaxy().system(pl().capitalSysId());
        if (cap == null)
            cap = g.galaxy().system(pl().homeSysId());
        if (cap == null)
            return;
        float ss = sectorSize();
        gridX = (float) Math.floor(cap.x() / ss) * ss;
        gridY = (float) Math.floor(cap.y() / ss) * ss;
        announceSector();
    }
    private void moveGrid(int dx, int dy) {
        float ss = sectorSize();
        if (gridX < 0 || gridY < 0) {
            gridHome();
            return;
        }
        float nx = gridX + dx * ss;
        float ny = gridY + dy * ss;
        if (nx < 0 || ny < 0 || nx >= g.galaxy().width() || ny >= g.galaxy().height()) {
            speak("Edge of the galaxy.");
            return;
        }
        gridX = nx;
        gridY = ny;
        announceSector();
    }
    List<StarSystem> systemsInSector(float x0, float y0, float size) {
        List<StarSystem> r = new ArrayList<>();
        for (StarSystem s : allSystems())
            if (s.x() >= x0 && s.x() < x0 + size && s.y() >= y0 && s.y() < y0 + size)
                r.add(s);
        r.sort(byName());
        return r;
    }
    private void announceSector() {
        float ss = sectorSize();
        int cols = (int) Math.ceil(g.galaxy().width() / ss);
        int rows = (int) Math.ceil(g.galaxy().height() / ss);
        int col = (int) (gridX / ss) + 1;
        int row = (int) (gridY / ss) + 1;
        List<StarSystem> in = systemsInSector(gridX, gridY, ss);
        StringBuilder sb = new StringBuilder();
        sb.append("Sector column ").append(col).append(" of ").append(cols)
          .append(", row ").append(row).append(" of ").append(rows).append(". ");
        if (in.isEmpty())
            sb.append("Empty space.");
        else {
            sb.append(Fmt.plural(in.size(), "system")).append(": ");
            List<String> names = new ArrayList<>();
            for (StarSystem s : in)
                names.add(StarSystemAccessibility.name(s) + ", " + StarSystemAccessibility.ownership(s));
            sb.append(Fmt.join(names, "; ")).append('.');
            // the first system becomes the selection of the "all systems" list
            StarSystem first = in.get(0);
            viewIndex[view] = list.index();
            view = View.ALL.ordinal();
            list.title(currentView().title);
            list.refresh();
            for (int i=0;i<list.size();i++)
                if (list.items().get(i).data() == first) {
                    list.index(i);
                    break;
                }
            selectOnMap(first);
            if (in.size() > 1)
                sb.append(" Selected ").append(StarSystemAccessibility.name(first)).append('.');
        }
        List<Object> fleets = new ArrayList<>();
        for (ShipFleet fl : pl().orderedFleets())
            if (fl.x() >= gridX && fl.x() < gridX + ss && fl.y() >= gridY && fl.y() < gridY + ss && fl.isInTransit())
                fleets.add(fl);
        for (Object o : alienFleets()) {
            float x = o instanceof ShipFleet ? ((ShipFleet) o).x() : ((Transport) o).x();
            float y = o instanceof ShipFleet ? ((ShipFleet) o).y() : ((Transport) o).y();
            boolean transit = o instanceof ShipFleet ? ((ShipFleet) o).isInTransit() : true;
            if (transit && x >= gridX && x < gridX + ss && y >= gridY && y < gridY + ss)
                fleets.add(o);
        }
        if (!fleets.isEmpty())
            sb.append(' ').append(Fmt.plural(fleets.size(), "fleet")).append(" in transit here.");
        speak(sb.toString());
    }

    // ------------------------------------------------------------------
    // system actions
    // ------------------------------------------------------------------
    void openSystemMenu(StarSystem s) {
        selectOnMap(s);
        AccessMenu m = new AccessMenu(StarSystemAccessibility.name(s), () -> systemActions(s));
        manager().openMenu(m);
    }
    List<AccessItem> systemActions(StarSystem s) {
        List<AccessItem> items = new ArrayList<>();
        Empire p = pl();
        items.add(AccessItem.of(() -> "Description: " + StarSystemAccessibility.shortLine(s, false))
            .detail(() -> StarSystemAccessibility.full(s))
            .onActivate(() -> speakForced(StarSystemAccessibility.full(s))));
        boolean mine = s.empire() == p && s.colony() != null;
        if (mine)
            items.addAll(PlanetAccessibility.colonyItems(s));
        // own fleets here
        ShipFleet here = s.orbitingFleetForEmpire(p);
        if (here != null && !here.isEmpty())
            items.add(AccessItem.of(() -> "Your fleet here: " + FleetAccessibility.composition(here))
                .detail(() -> FleetAccessibility.full(here))
                .onActivate(() -> FleetActions.openFleetMenu(this, here)));
        for (ShipFleet fl : s.exitingFleets()) {
            if (fl.empire() == p && fl.isActive())
                items.add(AccessItem.of(() -> "Your departing fleet: " + FleetAccessibility.brief(fl))
                    .detail(() -> FleetAccessibility.full(fl))
                    .onActivate(() -> FleetActions.openFleetMenu(this, fl)));
        }
        // send fleets here
        items.add(AccessItem.of("Send one of your fleets here")
            .onActivate(() -> FleetActions.openFleetsToSystem(this, s)));
        if (mine) {
            if (p.canSendTransportsFrom(s))
                items.add(AccessItem.of("Send transports from here: move population to another of your colonies, or troops to invade")
                    .detail(() -> Fmt.clean(g.text("MAIN_HELP_2G")))
                    .onActivate(() -> TransportActions.openTransportMenu(this, s, false)));
            if (s.colony().transport().size() > 0)
                items.add(AccessItem.of(() -> "Cancel transport of " + s.colony().transport().size()
                        + " to " + FleetAccessibility.sysName(s.colony().transport().destination()))
                    .onActivate(() -> {
                        p.cancelTransport(s);
                        speak("Transport cancelled.");
                        PlanetAccessibility.repaintMap();
                    }));
            if (p.canRallyFleetsFrom(s.id)) {
                items.add(AccessItem.of(() -> {
                        StarSystem r = p.sv.rallySystem(s.id);
                        return r == null ? "Set rally point for new ships" : "Rally point: " + FleetAccessibility.sysName(r) + ", change";
                    })
                    .onActivate(() -> TransportActions.openRallyMenu(this, s)));
                if (p.sv.rallySystem(s.id) != null)
                    items.add(AccessItem.of("Stop rally point").onActivate(() -> {
                        p.sv.stopRally(s.id);
                        speak("Rally point removed.");
                        PlanetAccessibility.repaintMap();
                    }));
            }
        }
        // visible alien fleets here
        List<ShipFleet> known = p.sv.orbitingFleets(s.id);
        if (known != null) {
            for (ShipFleet fl : known) {
                if (fl == null || fl.empire() == p || !fl.visibleTo(p))
                    continue;
                items.add(AccessItem.of(() -> FleetAccessibility.brief(fl))
                    .detail(() -> FleetAccessibility.full(fl))
                    .onActivate(() -> speakForced(FleetAccessibility.full(fl))));
            }
        }
        items.add(AccessItem.of("Nearby systems").onActivate(() -> openNearby(s)));
        items.add(AccessItem.of(() -> "Flag colour: " + flagName(s)).onAdjust(d -> {
            p.sv.toggleFlagColor(s.id, d < 0);
            PlanetAccessibility.repaintMap();
        }).detail(() -> "Left and Right arrows change the marker flag of this system."));
        return items;
    }
    private static String flagName(StarSystem s) {
        int id = pl().sv.flagColorId(s.id);
        String[] names = { "none", "white", "red", "blue", "green", "yellow", "aqua", "orange", "light blue", "purple", "pink" };
        return id >= 0 && id < names.length ? names[id] : String.valueOf(id);
    }
    private void openNearby(StarSystem from) {
        List<StarSystem> all = allSystems();
        all.remove(from);
        all.sort((a, b) -> Float.compare(from.distanceTo(a), from.distanceTo(b)));
        List<StarSystem> near = all.subList(0, Math.min(10, all.size()));
        AccessMenu m = new AccessMenu("Systems near " + StarSystemAccessibility.name(from), () -> {
            List<AccessItem> items = new ArrayList<>();
            for (StarSystem s : near)
                items.add(AccessItem.of(() -> StarSystemAccessibility.name(s) + ", " + StarSystemAccessibility.relativeTo(from, s)
                        + ", " + StarSystemAccessibility.ownership(s))
                    .detail(() -> StarSystemAccessibility.full(s))
                    .onActivate(() -> {
                        manager().closeAllMenus();
                        jumpToSystem(s);
                    }));
            return items;
        });
        manager().openMenu(m);
    }
    MainUI ui() { return ui; }
}
