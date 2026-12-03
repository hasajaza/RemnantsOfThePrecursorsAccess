/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.Locale;

/** A key code plus Ctrl/Shift/Alt modifiers, parsed from text like "Ctrl+Shift+F". */
public final class KeyBinding {
    public final int keyCode;
    public final boolean ctrl, shift, alt;

    public KeyBinding(int code, boolean c, boolean s, boolean a) {
        keyCode = code; ctrl = c; shift = s; alt = a;
    }
    public static KeyBinding of(KeyEvent e) {
        int m = e.getModifiersEx();
        return new KeyBinding(e.getKeyCode(),
                (m & InputEvent.CTRL_DOWN_MASK) != 0,
                (m & InputEvent.SHIFT_DOWN_MASK) != 0,
                (m & InputEvent.ALT_DOWN_MASK) != 0);
    }
    /** Parse "Ctrl+Shift+F", "F2", "Page_Down", "Shift+Tab". Returns null if invalid. */
    public static KeyBinding parse(String s) {
        if (s == null)
            return null;
        String[] parts = s.trim().split("\\+");
        boolean c=false, sh=false, a=false;
        int code = KeyEvent.VK_UNDEFINED;
        for (String p0 : parts) {
            String p = p0.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
            if (p.isEmpty())
                continue;
            if (p.equals("CTRL") || p.equals("CONTROL"))
                c = true;
            else if (p.equals("SHIFT"))
                sh = true;
            else if (p.equals("ALT"))
                a = true;
            else {
                code = codeFor(p);
                if (code == KeyEvent.VK_UNDEFINED)
                    return null;
            }
        }
        if (code == KeyEvent.VK_UNDEFINED)
            return null;
        return new KeyBinding(code, c, sh, a);
    }
    private static int codeFor(String p) {
        switch (p) {
            case "PGUP": case "PAGEUP": return KeyEvent.VK_PAGE_UP;
            case "PGDN": case "PAGEDOWN": return KeyEvent.VK_PAGE_DOWN;
            case "ESC": return KeyEvent.VK_ESCAPE;
            case "RETURN": return KeyEvent.VK_ENTER;
            case "DEL": return KeyEvent.VK_DELETE;
            case "INS": return KeyEvent.VK_INSERT;
            default: break;
        }
        try {
            return KeyEvent.class.getField("VK_" + p).getInt(null);
        }
        catch (Exception e) {
            return KeyEvent.VK_UNDEFINED;
        }
    }
    /** Text form that parse() accepts, e.g. "Ctrl+Shift+F". */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        if (ctrl) sb.append("Ctrl+");
        if (alt) sb.append("Alt+");
        if (shift) sb.append("Shift+");
        sb.append(vkName(keyCode));
        return sb.toString();
    }
    /** Locale-independent key name, e.g. PAGE_DOWN for VK_PAGE_DOWN. */
    public static String vkName(int code) {
        for (java.lang.reflect.Field f : KeyEvent.class.getFields()) {
            if (f.getName().startsWith("VK_") && f.getType() == int.class) {
                try {
                    if (f.getInt(null) == code)
                        return f.getName().substring(3);
                }
                catch (Exception e) { }
            }
        }
        return String.valueOf(code);
    }
    /** Spoken form, e.g. "Control Shift F". */
    public String spoken() {
        StringBuilder sb = new StringBuilder();
        if (ctrl) sb.append("Control ");
        if (alt) sb.append("Alt ");
        if (shift) sb.append("Shift ");
        sb.append(KeyEvent.getKeyText(keyCode));
        return sb.toString();
    }
    public boolean isModifierOnly() {
        return keyCode == KeyEvent.VK_CONTROL || keyCode == KeyEvent.VK_SHIFT
            || keyCode == KeyEvent.VK_ALT || keyCode == KeyEvent.VK_META
            || keyCode == KeyEvent.VK_ALT_GRAPH || keyCode == KeyEvent.VK_WINDOWS;
    }
    @Override
    public boolean equals(Object o) {
        if (!(o instanceof KeyBinding))
            return false;
        KeyBinding k = (KeyBinding) o;
        return k.keyCode == keyCode && k.ctrl == ctrl && k.shift == shift && k.alt == alt;
    }
    @Override
    public int hashCode() {
        return keyCode * 8 + (ctrl ? 4 : 0) + (shift ? 2 : 0) + (alt ? 1 : 0);
    }
}
