/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access;

import java.text.DecimalFormat;
import java.util.List;

/** Formatting helpers producing short, screen-reader friendly text. */
public final class Fmt {
    private static final DecimalFormat ONE_DECIMAL = new DecimalFormat("0.#");
    private Fmt() { }

    public static String num(float f) {
        synchronized (ONE_DECIMAL) {
            return ONE_DECIMAL.format(f);
        }
    }
    public static String num(double d) { return num((float) d); }
    public static String integer(float f) { return String.valueOf(Math.round(f)); }
    public static String pct(float fraction) { return Math.round(fraction * 100) + " percent"; }
    public static String bc(float f) { return integer(f) + " BC"; }
    public static String ly(float f) { return num(f) + " light years"; }
    public static String turns(int t) { return t == 1 ? "1 turn" : t + " turns"; }
    public static String plural(int n, String singular, String plural) {
        return n + " " + (n == 1 ? singular : plural);
    }
    public static String plural(int n, String singular) {
        return plural(n, singular, singular + "s");
    }
    /** Map coordinates are light years from the top-left corner of the galaxy. */
    public static String coords(float x, float y) {
        return "x " + Math.round(x) + ", y " + Math.round(y);
    }
    /** Compass direction from (x0,y0) to (x1,y1); the map's y axis points south. */
    public static String direction(float x0, float y0, float x1, float y1) {
        float dx = x1 - x0;
        float dy = y0 - y1; // north is up
        if (Math.abs(dx) < 0.01f && Math.abs(dy) < 0.01f)
            return "here";
        double deg = Math.toDegrees(Math.atan2(dx, dy));
        if (deg < 0)
            deg += 360;
        String[] dirs = { "north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west" };
        return dirs[(int) Math.round(deg / 45) % 8];
    }
    public static String join(List<String> parts, String sep) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p == null || p.trim().isEmpty())
                continue;
            if (sb.length() > 0)
                sb.append(sep);
            sb.append(p.trim());
        }
        return sb.toString();
    }
    public static String sentences(String... parts) {
        return sentences(java.util.Arrays.asList(parts));
    }
    public static String sentences(List<String> parts) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p == null)
                continue;
            String t = p.trim();
            if (t.isEmpty())
                continue;
            if (sb.length() > 0)
                sb.append(' ');
            sb.append(t);
            char last = t.charAt(t.length()-1);
            if (last != '.' && last != '!' && last != '?' && last != ':')
                sb.append('.');
        }
        return sb.toString();
    }
    /** Remove game text markup such as [tokens] that are not replaced. */
    public static String clean(String s) {
        if (s == null)
            return "";
        return s.replace("\\n", " ").replace('\n', ' ').replaceAll("\\s+", " ").trim();
    }
    /** First letter in lower case, for a sentence used inside a longer line. */
    public static String lower(String s) {
        if (s == null || s.isEmpty())
            return "";
        return Character.toLowerCase(s.charAt(0)) + s.substring(1);
    }
    public static String capitalize(String s) {
        if (s == null || s.isEmpty())
            return "";
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
