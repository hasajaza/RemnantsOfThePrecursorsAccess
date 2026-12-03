/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import rotp.ui.access.speech.SpeechManager;

/**
 * A navigable list of {@link AccessItem}s with a cursor. The items are
 * rebuilt from a supplier whenever {@link #refresh()} is called, keeping
 * the cursor on the same position where possible.
 *
 * Standard keys: Up/Down move, Home/End jump, Left/Right adjust, Enter
 * activates, Space toggles, a letter jumps to the next item starting with
 * that letter (only in modal menus, where letters are not game keys).
 */
public class AccessList {
    private final Supplier<List<AccessItem>> source;
    private List<AccessItem> items = new ArrayList<>();
    private int index = 0;
    private String title;
    private boolean announcePosition = true;

    public AccessList(String title, Supplier<List<AccessItem>> source) {
        this.title = title;
        this.source = source;
        refresh();
    }
    public String title()            { return title; }
    public void title(String t)      { title = t; }
    public void announcePosition(boolean b) { announcePosition = b; }
    public List<AccessItem> items()  { return items; }
    public int index()               { return index; }
    public int size()                { return items.size(); }
    public boolean isEmpty()         { return items.isEmpty(); }
    public void index(int i) {
        index = items.isEmpty() ? 0 : Math.max(0, Math.min(items.size()-1, i));
    }
    public AccessItem current() {
        if (items.isEmpty())
            return null;
        index(index);
        return items.get(index);
    }
    public void refresh() {
        List<AccessItem> newItems;
        try {
            newItems = source.get();
        }
        catch (Throwable t) {
            AccessibilityManager.report(t);
            newItems = null;
        }
        items = newItems == null ? new ArrayList<>() : newItems;
        index(index);
    }
    public String currentSpoken() {
        AccessItem it = current();
        if (it == null)
            return "Empty list.";
        String s = it.spoken();
        if (announcePosition && SpeechManager.instance().verbosity() >= SpeechManager.LEVEL_NORMAL)
            s = s + ", " + (index+1) + " of " + items.size();
        return s;
    }
    /** Spoken when the list is first presented. */
    public String introduction() {
        StringBuilder sb = new StringBuilder();
        if (title != null && !title.isEmpty())
            sb.append(title).append(". ");
        if (items.isEmpty())
            sb.append("Empty list.");
        else
            sb.append(currentSpoken());
        return sb.toString();
    }
    private void speakCurrent() {
        SpeechManager.instance().say(currentSpoken());
        AccessItem it = current();
        if (it != null && SpeechManager.instance().verbosity() >= SpeechManager.LEVEL_HIGH) {
            String d = it.detail();
            if (!d.isEmpty())
                SpeechManager.instance().detail(d);
        }
    }
    public void move(int delta) {
        if (items.isEmpty()) {
            SpeechManager.instance().say("Empty list.");
            return;
        }
        int newIndex = index + delta;
        if (newIndex < 0 || newIndex >= items.size()) {
            // wrap around, with an audible hint
            newIndex = newIndex < 0 ? items.size()-1 : 0;
            index = newIndex;
            SpeechManager.instance().say((delta > 0 ? "Top. " : "Bottom. ") + currentSpoken());
            return;
        }
        index = newIndex;
        speakCurrent();
    }
    public void first() { index = 0; speakCurrent(); }
    public void last()  { index = Math.max(0, items.size()-1); speakCurrent(); }

    /** Jump to the next item whose label starts with the typed letter. */
    public boolean jumpToLetter(char ch) {
        if (items.isEmpty() || !Character.isLetterOrDigit(ch))
            return false;
        char lc = Character.toLowerCase(ch);
        for (int n=1;n<=items.size();n++) {
            int i = (index + n) % items.size();
            String l = items.get(i).label().trim();
            if (!l.isEmpty() && Character.toLowerCase(l.charAt(0)) == lc) {
                index = i;
                speakCurrent();
                return true;
            }
        }
        return false;
    }
    /**
     * Handle a navigation command for this list. Returns true if the
     * command was used.
     */
    public boolean handle(Command c) {
        AccessItem it;
        switch (c) {
            case NAV_NEXT:  move(1);  return true;
            case NAV_PREV:  move(-1); return true;
            case NAV_FIRST: first();  return true;
            case NAV_LAST:  last();   return true;
            case NAV_ACTIVATE:
                it = current();
                if (it == null) {
                    SpeechManager.instance().say("Empty list.");
                    return true;
                }
                if (!it.enabled()) {
                    SpeechManager.instance().say(it.label() + " is not available now.");
                    return true;
                }
                if (it.canActivate())
                    it.activate();
                else if (it.canToggle()) {
                    it.toggle();
                    SpeechManager.instance().say(it.label());
                }
                else if (it.canAdjust()) {
                    it.adjust(1);
                    SpeechManager.instance().say(it.label());
                }
                else {
                    String d = it.detail();
                    SpeechManager.instance().force(d.isEmpty() ? it.label() : d);
                }
                return true;
            case NAV_INCREASE:
            case NAV_DECREASE:
                it = current();
                if (it == null || !it.canAdjust())
                    return false;
                if (!it.enabled()) {
                    SpeechManager.instance().say(it.label() + " cannot be changed now.");
                    return true;
                }
                it.adjust(c == Command.NAV_INCREASE ? 1 : -1);
                SpeechManager.instance().say(it.label());
                return true;
            case NAV_TOGGLE:
                it = current();
                if (it == null || !it.canToggle())
                    return false;
                it.toggle();
                SpeechManager.instance().say(it.label());
                return true;
            default:
                return false;
        }
    }
}
