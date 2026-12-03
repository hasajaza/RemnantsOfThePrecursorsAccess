/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * User settings for the accessibility layer, stored as plain text in
 * accessibility.ini next to Remnants.jar so they can also be edited with
 * Notepad. Unknown or invalid lines are ignored; missing values fall back
 * to the defaults below. The file is (re)written with comments whenever a
 * setting is changed from the in-game settings menu.
 */
public class AccessibilitySettings {
    public static final String FILE_NAME = "accessibility.ini";

    public boolean enabled = true;
    /** 0 = low, 1 = normal, 2 = high */
    public int verbosity = 1;
    public boolean useUniversalSpeech = true;
    /** Let Universal Speech use Windows SAPI when no screen reader is running. */
    public boolean sapiWhenNoScreenReader = true;
    /** auto, Jaws, NVDA, SAPI5, ... (Universal Speech engine names) */
    public String preferredEngine = "auto";
    /** Use PowerShell/System.Speech if UniversalSpeech.dll cannot be loaded. */
    public boolean powershellFallback = true;
    public boolean braille = true;
    public boolean speechLog = false;
    /** Speak a summary at the end of every turn. */
    public boolean turnSummary = true;
    /** Read coordinates when moving between star systems. */
    public boolean readCoordinates = true;
    /** Read the text of dialogs (diplomacy, news, discoveries) automatically. */
    public boolean autoReadDialogs = true;

    private final Map<Command, KeyBinding> keys = new EnumMap<>(Command.class);
    private File file;

    public AccessibilitySettings() {
        for (Command c : Command.values())
            keys.put(c, KeyBinding.parse(c.defaultKey));
    }
    public KeyBinding key(Command c)            { return keys.get(c); }
    public void key(Command c, KeyBinding k)    { keys.put(c, k); }
    public void resetKeys() {
        for (Command c : Command.values())
            keys.put(c, KeyBinding.parse(c.defaultKey));
    }
    public File file() { return file; }

    public static AccessibilitySettings load(File f) {
        AccessibilitySettings s = new AccessibilitySettings();
        s.file = f;
        if (f == null || !f.exists()) {
            s.save();
            return s;
        }
        Map<String,String> vals = new LinkedHashMap<>();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#") || line.startsWith(";") || line.startsWith("["))
                    continue;
                int eq = line.indexOf('=');
                if (eq <= 0)
                    continue;
                vals.put(line.substring(0, eq).trim().toLowerCase(), line.substring(eq+1).trim());
            }
        }
        catch (Exception e) {
            return s;
        }
        s.enabled = bool(vals, "enabled", s.enabled);
        s.verbosity = verbosityValue(vals.get("verbosity"), s.verbosity);
        s.useUniversalSpeech = bool(vals, "use_universal_speech", s.useUniversalSpeech);
        s.sapiWhenNoScreenReader = bool(vals, "sapi_when_no_screen_reader", s.sapiWhenNoScreenReader);
        if (vals.containsKey("preferred_engine"))
            s.preferredEngine = vals.get("preferred_engine");
        s.powershellFallback = bool(vals, "powershell_fallback", s.powershellFallback);
        s.braille = bool(vals, "braille", s.braille);
        s.speechLog = bool(vals, "speech_log", s.speechLog);
        s.turnSummary = bool(vals, "turn_summary", s.turnSummary);
        s.readCoordinates = bool(vals, "read_coordinates", s.readCoordinates);
        s.autoReadDialogs = bool(vals, "auto_read_dialogs", s.autoReadDialogs);
        for (Command c : Command.values()) {
            String v = vals.get("key." + c.name().toLowerCase());
            if (v != null) {
                if (v.equalsIgnoreCase("none"))
                    s.keys.put(c, null);
                else {
                    KeyBinding k = KeyBinding.parse(v);
                    if (k != null)
                        s.keys.put(c, k);
                }
            }
        }
        return s;
    }
    private static boolean bool(Map<String,String> m, String k, boolean def) {
        String v = m.get(k);
        if (v == null)
            return def;
        v = v.toLowerCase();
        if (v.equals("true") || v.equals("yes") || v.equals("on") || v.equals("1"))
            return true;
        if (v.equals("false") || v.equals("no") || v.equals("off") || v.equals("0"))
            return false;
        return def;
    }
    public static int verbosityValue(String v, int def) {
        if (v == null)
            return def;
        switch (v.trim().toLowerCase()) {
            case "low": case "0": return 0;
            case "normal": case "1": return 1;
            case "high": case "2": return 2;
            default: return def;
        }
    }
    public static String verbosityName(int v) {
        return v <= 0 ? "low" : v == 1 ? "normal" : "high";
    }
    public boolean save() {
        if (file == null)
            return false;
        try (PrintWriter out = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            out.println("# Remnants of the Precursors Accessibility Mod settings");
            out.println("# Edit with any text editor, or press Control F1 in the game.");
            out.println("# Values: true or false unless noted.");
            out.println();
            out.println("[speech]");
            out.println("# Turn the whole accessibility layer on or off");
            out.println("enabled=" + enabled);
            out.println("# low, normal or high");
            out.println("verbosity=" + verbosityName(verbosity));
            out.println("# Speak through JAWS, NVDA and other screen readers using Universal Speech");
            out.println("use_universal_speech=" + useUniversalSpeech);
            out.println("# When no screen reader is running, speak with the Windows SAPI voice");
            out.println("sapi_when_no_screen_reader=" + sapiWhenNoScreenReader);
            out.println("# auto, or one of: Jaws, NVDA, SAPI5, Windows eye, System access, Supernova, ZoomText, ZDSR, Cobra");
            out.println("preferred_engine=" + preferredEngine);
            out.println("# If UniversalSpeech.dll cannot be loaded, speak through PowerShell and System.Speech");
            out.println("powershell_fallback=" + powershellFallback);
            out.println("# Also send announcements to a braille display (where the screen reader supports it)");
            out.println("braille=" + braille);
            out.println("# Write every announcement to accessibility-speech.log (useful for bug reports)");
            out.println("speech_log=" + speechLog);
            out.println();
            out.println("[behaviour]");
            out.println("turn_summary=" + turnSummary);
            out.println("read_coordinates=" + readCoordinates);
            out.println("auto_read_dialogs=" + autoReadDialogs);
            out.println();
            out.println("[keys]");
            out.println("# key.COMMAND=Key  Examples: F2, Ctrl+Shift+F, Shift+Tab, Page_Down. Use none to disable.");
            for (Command c : Command.values()) {
                KeyBinding k = keys.get(c);
                out.println("# " + c.description);
                out.println("key." + c.name().toLowerCase() + "=" + (k == null ? "none" : k.toString()));
            }
            return true;
        }
        catch (Exception e) {
            return false;
        }
    }
}
