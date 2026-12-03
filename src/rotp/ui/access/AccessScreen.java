/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import rotp.ui.access.speech.SpeechManager;
import rotp.util.Base;

/**
 * Accessibility adapter for one game screen (or one state of a screen,
 * such as a galaxy map prompt). Screens never draw anything; they read
 * the game's own objects and translate keyboard commands into the same
 * method calls the original mouse handlers make.
 *
 * The manager asks the screen for {@link #stateKey()} on every tick; when
 * the key changes, {@link #onStateChanged()} is called so the screen can
 * announce new content (a new diplomatic message, a new combat turn...).
 */
public abstract class AccessScreen implements Base {
    protected AccessList list;
    private Object lastStateKey;

    /** Spoken name of the screen. */
    public abstract String name();
    /** Spoken after the name when the screen appears. */
    public String summary()            { return list == null ? "" : list.introduction(); }
    /** F7: the current selection. */
    public String selection()          { return list == null ? "Nothing selected." : list.currentSpoken(); }
    /** F8: details of the current selection. */
    public String context() {
        if (list == null || list.current() == null)
            return selection();
        String d = list.current().detail();
        return d.isEmpty() ? list.current().label() : d;
    }
    /** F6: the commands this screen supports, one per entry. */
    public List<String> actions() {
        List<String> a = new ArrayList<>();
        if (list != null) {
            a.add("Up and Down arrows: move through the list");
            a.add("Enter: activate the current item");
            a.add("Left and Right arrows: change the value of the current item where possible");
        }
        return a;
    }
    /** Identity of the content currently shown; see class comment. */
    public Object stateKey()           { return null; }
    public void onStateChanged()       { announce(); }
    public void onShow()               { if (list != null) list.refresh(); }
    public void onHide()               { }
    /** True if announcements should wait while the turn is being processed. */
    public boolean quietDuringTurn()   { return false; }
    /** Called about seven times a second while the screen is active. */
    public void poll()                 { }
    /** Called after a key was passed to the original game code. */
    public void afterGameKey(KeyEvent e) { }
    /**
     * Handle a screen-scoped command. Return true to consume the key so
     * the game does not also react to it.
     */
    public boolean handleCommand(Command c, KeyEvent e) {
        if (list != null) {
            if (c == Command.NAV_ACTIVATE || c == Command.NAV_NEXT || c == Command.NAV_PREV
                    || c == Command.NAV_FIRST || c == Command.NAV_LAST || c == Command.NAV_INCREASE
                    || c == Command.NAV_DECREASE || c == Command.NAV_TOGGLE) {
                list.refresh();
                return list.handle(c);
            }
        }
        return false;
    }
    /** Full announcement: name and summary. */
    public void announce() {
        String s = summary();
        speak(name() + (s == null || s.isEmpty() ? "" : ". " + s));
    }

    // ---- helpers used by all screens ----
    final boolean checkStateChange() {
        Object k;
        try {
            k = stateKey();
        }
        catch (Throwable t) {
            AccessibilityManager.report(t);
            k = null;
        }
        if (k == null && lastStateKey == null)
            return false;
        if (k != null && k.equals(lastStateKey))
            return false;
        lastStateKey = k;
        return true;
    }
    final void resetStateKey() {
        try { lastStateKey = stateKey(); } catch (Throwable t) { AccessibilityManager.report(t); lastStateKey = null; }
    }
    protected static SpeechManager speech()        { return SpeechManager.instance(); }
    protected static void speak(String s)          { SpeechManager.instance().say(s); }
    protected static void speakQueued(String s)    { SpeechManager.instance().say(s, SpeechManager.LEVEL_NORMAL, false, false); }
    protected static void important(String s)      { SpeechManager.instance().important(s); }
    protected static void detail(String s)         { SpeechManager.instance().detail(s); }
    protected static boolean high()                { return SpeechManager.instance().verbosity() >= SpeechManager.LEVEL_HIGH; }
    protected static boolean low()                 { return SpeechManager.instance().verbosity() <= SpeechManager.LEVEL_LOW; }
    protected static AccessibilityManager manager() { return AccessibilityManager.instance(); }
}
