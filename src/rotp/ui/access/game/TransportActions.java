/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.game;

import java.util.ArrayList;
import java.util.List;
import rotp.model.empires.Empire;
import rotp.model.galaxy.StarSystem;
import rotp.ui.access.AccessItem;
import rotp.ui.access.AccessMenu;
import rotp.ui.access.AccessibilityManager;
import rotp.ui.access.Fmt;
import rotp.ui.access.speech.SpeechManager;
import rotp.ui.sprites.SystemTransportSprite;
import static rotp.ui.access.game.G.g;

/**
 * Troop transports and rally points, using the same model calls as the
 * transport and rally panels of the galaxy map.
 */
public final class TransportActions {
    private TransportActions() { }

    static AccessibilityManager manager() { return AccessibilityManager.instance(); }
    static void say(String s) { SpeechManager.instance().say(s); }
    static Empire pl() { return g.player(); }

    /** Population sent to one of the player's colonies, troops to any other. */
    static String what(StarSystem dest, int n) {
        return dest.empire() == pl() ? n + " population" : Fmt.plural(n, "troop");
    }
    public static void openTransportMenu(GalaxyMapAccessibility map, StarSystem from, boolean unused) {
        Empire p = pl();
        final int max = p.sv.maxTransportsToSend(from.id);
        if (max <= 0) {
            say("No population can be sent from " + StarSystemAccessibility.name(from) + ".");
            return;
        }
        final int[] amount = { Math.max(1, max / 2) };
        List<StarSystem> dests = new ArrayList<>();
        for (StarSystem s : GalaxyMapAccessibility.allSystems()) {
            if (s != from && p.canSendTransportsTo(s))
                dests.add(s);
        }
        dests.sort((a, b) -> Float.compare(from.transportTimeTo(a), from.transportTimeTo(b)));
        AccessMenu m = new AccessMenu("Transports from " + StarSystemAccessibility.name(from), () -> {
            List<AccessItem> items = new ArrayList<>();
            items.add(AccessItem.of(() -> "Population to send: " + amount[0] + " of at most " + max)
                .onAdjust(d -> amount[0] = Math.max(1, Math.min(max, amount[0] + d)))
                .detail(() -> "Left and Right arrows change the number to send. Sent to one of your colonies they add to its population; sent to an enemy colony they fight as troops. " + Fmt.clean(g.text("MAIN_HELP_2G"))));
            items.add(AccessItem.of("Send all " + max).onActivate(() -> { amount[0] = max; say("Population to send: " + max); }));
            if (dests.isEmpty())
                items.add(AccessItem.of("No valid destination in range."));
            for (StarSystem s : dests) {
                items.add(AccessItem.of(() -> "Send to " + StarSystemAccessibility.name(s) + ", " + StarSystemAccessibility.ownership(s)
                        + ", " + Fmt.turns((int) Math.ceil(from.transportTimeTo(s))))
                    .detail(() -> StarSystemAccessibility.full(s))
                    .onActivate(() -> FleetActions.confirm("Send " + what(s, amount[0]) + " from "
                            + StarSystemAccessibility.name(from) + " to " + StarSystemAccessibility.name(s) + "?", () -> {
                        SystemTransportSprite spr = from.transportSprite();
                        spr.amt(amount[0]);
                        spr.clickedDest(s);
                        p.deployTransport(from);
                        PlanetAccessibility.repaintMap();
                        manager().closeAllMenus();
                        say("Transport of " + what(s, amount[0]) + " scheduled to " + StarSystemAccessibility.name(s)
                                + ". It launches when the turn ends.");
                    })));
            }
            return items;
        });
        manager().openMenu(m);
    }

    public static void openRallyMenu(GalaxyMapAccessibility map, StarSystem from) {
        Empire p = pl();
        List<StarSystem> dests = new ArrayList<>();
        for (StarSystem s : p.orderedColonies())
            if (s != from && p.canRallyFleetsTo(s.id))
                dests.add(s);
        AccessMenu m = new AccessMenu("Rally point for ships built at " + StarSystemAccessibility.name(from), () -> {
            List<AccessItem> items = new ArrayList<>();
            for (StarSystem s : dests)
                items.add(AccessItem.of(() -> StarSystemAccessibility.name(s) + ", " + StarSystemAccessibility.relativeTo(from, s))
                    .onActivate(() -> {
                        p.sv.rallySystem(from.id, s);
                        PlanetAccessibility.repaintMap();
                        manager().closeAllMenus();
                        say("New ships from " + StarSystemAccessibility.name(from) + " will rally at " + StarSystemAccessibility.name(s) + ".");
                    }));
            items.add(AccessItem.of(() -> "Forward rallies: " + (p.sv.forwardRallies(from.id) ? "on" : "off"))
                .onToggle(() -> p.sv.toggleForwardRallies(from.id))
                .onActivate(() -> { p.sv.toggleForwardRallies(from.id); say(p.sv.forwardRallies(from.id) ? "on" : "off"); })
                .detail(() -> "When on, ships arriving at this system from other rally points are sent on to this system's rally point."));
            return items;
        });
        manager().openMenu(m);
    }
}
