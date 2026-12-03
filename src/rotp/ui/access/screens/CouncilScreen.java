/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.screens;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import rotp.model.empires.Empire;
import rotp.model.empires.GalacticCouncil;
import rotp.ui.GalacticCouncilUI;
import rotp.ui.access.AccessItem;
import rotp.ui.access.AccessList;
import rotp.ui.access.AccessScreen;
import rotp.ui.access.Fmt;
import rotp.ui.access.game.FleetActions;
import rotp.ui.access.game.GameKeys;
import static rotp.ui.access.screens.Bases.BASE;

/** Galactic Council election: announcements, the player's vote, and the ruling. */
public class CouncilScreen extends AccessScreen {
    private final GalacticCouncilUI ui;
    public CouncilScreen(GalacticCouncilUI ui) {
        this.ui = ui;
        list = new AccessList("", this::items);
    }
    static GalacticCouncil c() { return BASE.galaxy().council(); }
    static String t(String k) { return BASE.text(k); }
    static String empireName(Empire e) {
        if (e == null)
            return "nobody";
        return e.isPlayer() ? "your empire, " + e.raceName() : e.name() + ", " + e.raceName();
    }
    @Override
    public String name() { return "Galactic Council"; }
    String message() {
        GalacticCouncil c = c();
        switch (ui.accessDisplayMode()) {
            case "ANNOUNCE": {
                String t2 = t("COUNCIL_CONVENE2");
                t2 = c.candidate1().replaceTokens(t2, "first");
                t2 = c.candidate2().replaceTokens(t2, "second");
                return Fmt.sentences(t("COUNCIL_CONVENE_TITLE"), t("COUNCIL_CONVENE"), t2,
                        BASE.text("COUNCIL_VOTES_REQUIRED", BASE.str(c.votesToElect())));
            }
            case "SHOW_VOTE_RESULT": {
                String v;
                if (c.lastVoter() == null)
                    v = "";
                else if (c.lastVoted() == null)
                    v = c.lastVoter().replaceTokens(BASE.text("COUNCIL_CAST_ABSTAIN", c.lastVotes()), "voter");
                else {
                    v = BASE.text("COUNCIL_CAST_VOTE", BASE.str(c.lastVotes()));
                    v = c.lastVoter().replaceTokens(v, "voter");
                    v = c.lastVoted().replaceTokens(v, "candidate");
                }
                return Fmt.sentences(v, totals());
            }
            case "ASK_PLAYER_VOTE":
                return Fmt.sentences(t("COUNCIL_CAST_PROMPT_TITLE"), BASE.text("COUNCIL_CAST_PROMPT", BASE.str(c.nextVotes())), totals());
            case "NO_WINNER":
                return Fmt.sentences(t("COUNCIL_ADJOURN_TITLE"), t("COUNCIL_ADJOURN"), totals());
            case "ACCEPT_RULING":
                return Fmt.sentences(t("COUNCIL_ELECTED_TITLE"), "Elected: " + empireName(c.leader()), totals(),
                        "Accepting the ruling ends the game. Rejecting it means war against the elected ruler and the empires that accept the ruling.");
            case "SUMMARY":
                return voterSummary();
            default:
                return "";
        }
    }
    static String totals() {
        GalacticCouncil c = c();
        return empireName(c.candidate1()) + ": " + Fmt.plural(c.votes1(), "vote") + ". "
             + empireName(c.candidate2()) + ": " + Fmt.plural(c.votes2(), "vote") + ". "
             + BASE.text("COUNCIL_VOTES_REQUIRED", BASE.str(c.votesToElect()));
    }
    static String voterSummary() {
        GalacticCouncil c = c();
        List<String> parts = new ArrayList<>();
        parts.add(BASE.text("COUNCIL_SUMMARY", BASE.str(c.votesToElect())));
        for (Empire e : c.voters())
            parts.add(empireName(e) + ", " + Fmt.plural(c.votes(e), "vote") + (c.hasVoted(e) ? ", has voted" : ""));
        return Fmt.sentences(parts);
    }
    @Override
    public String summary() { return message() + " " + list.currentSpoken(); }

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
        GalacticCouncil c = c();
        switch (ui.accessDisplayMode()) {
            case "ASK_PLAYER_VOTE":
                items.add(key("1: vote for " + empireName(c.candidate1()), KeyEvent.VK_1));
                items.add(key("2: vote for " + empireName(c.candidate2()), KeyEvent.VK_2));
                items.add(key("3: " + t("COUNCIL_CHOICE_ABSTAIN"), KeyEvent.VK_3));
                break;
            case "ACCEPT_RULING":
                items.add(AccessItem.of("1: " + t("COUNCIL_ACCEPT_RULING")).onActivate(() ->
                    FleetActions.confirm(t("COUNCIL_ACCEPT_RULING") + "?", () -> GameKeys.press(KeyEvent.VK_1))));
                items.add(AccessItem.of("2: " + t("COUNCIL_REJECT_RULING")).onActivate(() ->
                    FleetActions.confirm(t("COUNCIL_REJECT_RULING") + "? This means war.", () -> GameKeys.press(KeyEvent.VK_2))));
                break;
            default:
                items.add(key(t("COUNCIL_CONTINUE"), KeyEvent.VK_1));
        }
        items.add(AccessItem.of("Voter summary").onActivate(() -> speech().force(voterSummary())));
        items.add(AccessItem.of(() -> "Message: " + message()));
        return items;
    }
    @Override
    public Object stateKey() {
        GalacticCouncil c = c();
        return ui.accessDisplayMode() + "/" + c.votes1() + "/" + c.votes2() + "/" + c.lastVoter();
    }
    @Override
    public void onStateChanged() {
        list.refresh();
        list.index(0);
        announce();
    }
}
