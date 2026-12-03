/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access;

import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * One entry in an accessible list: a menu option, a setting, a slider, a
 * star system, a fleet... The label is evaluated every time it is spoken,
 * so it always reflects the current game state.
 */
public class AccessItem {
    private final Supplier<String> label;
    private Supplier<String> detail;
    private Runnable activate;
    private IntConsumer adjust;
    private Runnable toggle;
    private BooleanSupplier enabled;
    private Object data;

    public AccessItem(Supplier<String> label) { this.label = label; }
    public static AccessItem of(String fixedLabel)     { return new AccessItem(() -> fixedLabel); }
    public static AccessItem of(Supplier<String> l)    { return new AccessItem(l); }

    public AccessItem onActivate(Runnable r)       { activate = r; return this; }
    public AccessItem onAdjust(IntConsumer c)      { adjust = c; return this; }
    public AccessItem onToggle(Runnable r)         { toggle = r; return this; }
    public AccessItem detail(Supplier<String> s)   { detail = s; return this; }
    public AccessItem enabledWhen(BooleanSupplier b) { enabled = b; return this; }
    public AccessItem data(Object o)               { data = o; return this; }

    public Object data()            { return data; }
    public boolean canActivate()    { return activate != null; }
    public boolean canAdjust()      { return adjust != null; }
    public boolean canToggle()      { return toggle != null; }
    public boolean enabled() {
        try { return enabled == null || enabled.getAsBoolean(); }
        catch (Throwable t) { AccessibilityManager.report(t); return false; }
    }
    public String label() {
        try {
            String s = label.get();
            return s == null ? "" : s;
        }
        catch (Throwable t) {
            AccessibilityManager.report(t);
            return "unavailable";
        }
    }
    public String detail() {
        if (detail == null)
            return "";
        try {
            String s = detail.get();
            return s == null ? "" : s;
        }
        catch (Throwable t) {
            AccessibilityManager.report(t);
            return "";
        }
    }
    /** Label plus "unavailable" when disabled. */
    public String spoken() {
        String l = label();
        return enabled() ? l : l + ", unavailable";
    }
    public void activate()          { if (activate != null) activate.run(); }
    public void adjust(int dir)     { if (adjust != null) adjust.accept(dir); }
    public void toggle()            { if (toggle != null) toggle.run(); }
}
