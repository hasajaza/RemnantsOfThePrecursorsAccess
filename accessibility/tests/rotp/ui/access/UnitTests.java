/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access;

import java.awt.event.KeyEvent;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import rotp.ui.access.speech.SpeechEngine;
import rotp.ui.access.speech.SpeechManager;
import rotp.ui.access.speech.UniversalSpeechAdapter;

/**
 * Unit tests for the accessibility layer that need no game and no screen.
 * Plain Java, no test framework: run with
 *   java -cp classes rotp.ui.access.UnitTests [reportFile]
 * Exit code 0 when every check passes, 1 otherwise.
 */
public class UnitTests {
    static final List<String> results = new ArrayList<>();
    static int failures = 0;

    static void check(String name, boolean ok, Object info) {
        results.add((ok ? "PASS " : "FAIL ") + name + (ok || info == null ? "" : " -- " + info));
        if (!ok)
            failures++;
    }
    static void eq(String name, Object expected, Object actual) {
        boolean ok = expected == null ? actual == null : expected.equals(actual);
        check(name, ok, "expected <" + expected + "> got <" + actual + ">");
    }

    /** Engine that records what reaches the speech output. */
    static final class RecordingEngine implements SpeechEngine {
        final List<String> said = new ArrayList<>();
        int stops = 0;
        boolean failSay = false;
        @Override public String name() { return "Recording"; }
        @Override public boolean init() { return true; }
        @Override public synchronized boolean say(String t, boolean interrupt) {
            if (failSay)
                throw new IllegalStateException("simulated engine failure");
            said.add(t);
            return true;
        }
        @Override public synchronized boolean stop() { stops++; return true; }
        synchronized List<String> copy() { return new ArrayList<>(said); }
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        fmt();
        keyBindings();
        commands();
        settings();
        joinSentence();
        speech();
        list();
        universalSpeechWithoutDll();

        StringBuilder sb = new StringBuilder();
        sb.append("Accessibility unit tests\n");
        sb.append("Java ").append(System.getProperty("java.version")).append(", ").append(System.getProperty("os.name")).append("\n\n");
        for (String r : results)
            sb.append(r).append('\n');
        sb.append("\n").append(results.size() - failures).append(" passed, ").append(failures).append(" failed\n");
        System.out.print(sb);
        if (args.length > 0)
            Files.write(new File(args[0]).toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));
        System.exit(failures == 0 ? 0 : 1);
    }

    static void fmt() {
        eq("Fmt.plural one", "1 ship", Fmt.plural(1, "ship"));
        eq("Fmt.plural many", "3 ships", Fmt.plural(3, "ship"));
        eq("Fmt.plural irregular", "2 colonies", Fmt.plural(2, "colony", "colonies"));
        eq("Fmt.turns singular", "1 turn", Fmt.turns(1));
        eq("Fmt.pct", "25 percent", Fmt.pct(0.25f));
        String s = Fmt.sentences("Year 2300", "Treasury 5 BC.", "", "At war");
        check("Fmt.sentences ends parts with one full stop", s.contains("Year 2300.") && s.contains("Treasury 5 BC.") && !s.contains(".."), s);
        check("Fmt.sentences skips empty parts", !s.contains(". ."), s);
        eq("SpeechManager.clean collapses whitespace and markup", "a b c", SpeechManager.clean("  a\n\t b ^ |c  "));
    }

    static void keyBindings() {
        KeyBinding k = KeyBinding.parse("Ctrl+Shift+F");
        check("parse Ctrl+Shift+F", k != null && k.ctrl && k.shift && !k.alt && k.keyCode == KeyEvent.VK_F, k);
        KeyBinding f1 = KeyBinding.parse("F1");
        check("parse F1", f1 != null && f1.keyCode == KeyEvent.VK_F1 && !f1.ctrl, f1);
        KeyBinding pd = KeyBinding.parse("Page_Down");
        check("parse Page_Down", pd != null && pd.keyCode == KeyEvent.VK_PAGE_DOWN, pd);
        check("round trip through toString", k != null && k.equals(KeyBinding.parse(k.toString())), k);
        check("equal bindings have equal hash codes", k != null && k.hashCode() == KeyBinding.parse("ctrl+shift+f").hashCode(), null);
        KeyBinding none = KeyBinding.parse("none");
        check("'none' disables a command", none == null, none);
        KeyBinding bad = KeyBinding.parse("Ctrl+NoSuchKey");
        check("unknown key name is rejected", bad == null, bad);
        check("spoken form is readable", f1 != null && !f1.spoken().isEmpty(), f1 == null ? null : f1.spoken());
    }

    static void commands() {
        Map<KeyBinding, Command> global = new HashMap<>();
        Map<KeyBinding, List<Command>> all = new HashMap<>();
        boolean parseOk = true;
        for (Command c : Command.values()) {
            KeyBinding k = KeyBinding.parse(c.defaultKey);
            if (k == null) {
                parseOk = false;
                results.add("NOTE default key of " + c + " does not parse: " + c.defaultKey);
                continue;
            }
            all.computeIfAbsent(k, x -> new ArrayList<>()).add(c);
            if (c.scope == Command.Scope.GLOBAL)
                global.put(k, c);
        }
        check("every default key parses", parseOk, null);
        List<String> clashes = new ArrayList<>();
        for (Map.Entry<KeyBinding, List<Command>> e : all.entrySet()) {
            boolean hasGlobal = false;
            for (Command c : e.getValue())
                hasGlobal |= c.scope == Command.Scope.GLOBAL;
            if (hasGlobal && e.getValue().size() > 1)
                clashes.add(e.getKey() + " " + e.getValue());
        }
        check("no global command shares its key with another command", clashes.isEmpty(), clashes);
        for (String f : Arrays.asList("F1", "F2", "F3", "F4", "F5", "F6", "F7", "F8"))
            check("specified key " + f + " is a global command", global.containsKey(KeyBinding.parse(f)), null);
    }

    static void settings() throws Exception {
        File dir = Files.createTempDirectory("rotp-access").toFile();
        File f = new File(dir, AccessibilitySettings.FILE_NAME);
        AccessibilitySettings s = AccessibilitySettings.load(f);
        check("missing file gives defaults", s.enabled && s.verbosity == SpeechManager.LEVEL_NORMAL && s.useUniversalSpeech, null);
        check("defaults have the F1 help key", KeyBinding.parse("F1").equals(s.key(Command.HELP)), s.key(Command.HELP));
        s.verbosity = SpeechManager.LEVEL_HIGH;
        s.preferredEngine = "NVDA";
        s.key(Command.REPEAT, KeyBinding.parse("Ctrl+R"));
        s.key(Command.STATUS, null);
        check("save writes the file", s.save() && f.exists(), f);
        AccessibilitySettings r = AccessibilitySettings.load(f);
        eq("verbosity survives save and load", SpeechManager.LEVEL_HIGH, r.verbosity);
        eq("preferred engine survives save and load", "NVDA", r.preferredEngine);
        eq("rebound key survives save and load", KeyBinding.parse("Ctrl+R"), r.key(Command.REPEAT));
        eq("disabled key survives save and load", null, r.key(Command.STATUS));
        String text = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        check("file is commented plain text", text.contains("#") && text.contains("verbosity=high"), null);

        Files.write(f.toPath(), "[speech]\nverbosity=loud\nenabled=maybe\n[keys]\nkey.help=Ctrl+Nonsense\nunknown line\n".getBytes(StandardCharsets.UTF_8));
        AccessibilitySettings bad = AccessibilitySettings.load(f);
        check("invalid values fall back to defaults", bad.verbosity == SpeechManager.LEVEL_NORMAL && bad.enabled, null);
        check("invalid key falls back to the default key", KeyBinding.parse("F1").equals(bad.key(Command.HELP)), bad.key(Command.HELP));
        eq("verbosity names", "low", AccessibilitySettings.verbosityName(0));
        eq("verbosity parse", 2, AccessibilitySettings.verbosityValue("high", 1));
        f.delete();
        dir.delete();
    }

    static void joinSentence() {
        eq("join adds a full stop", "Fleets. 3 items", AccessibilityManager.joinSentence("Fleets", "3 items"));
        eq("join keeps a question mark", "Send ships? Yes, confirm", AccessibilityManager.joinSentence("Send ships?", "Yes, confirm"));
        eq("join with empty second part", "Fleets", AccessibilityManager.joinSentence("Fleets", ""));
    }

    static void speech() throws Exception {
        SpeechManager sm = SpeechManager.instance();
        RecordingEngine eng = new RecordingEngine();
        List<String> heard = new ArrayList<>();
        sm.addListener(heard::add);
        sm.start(false, false, "auto", false, null, eng);
        long end = System.currentTimeMillis() + 3000;
        while (!sm.ready() && System.currentTimeMillis() < end)
            Thread.sleep(10);
        check("speech thread starts with the given engine", sm.ready() && sm.engineDescription().equals("Recording"), sm.engineDescription());

        sm.verbosity(SpeechManager.LEVEL_NORMAL);
        sm.say("Galaxy map");
        sm.say("Galaxy map");
        sm.drain(1000);
        Thread.sleep(100);
        check("duplicate announcement within 400 ms is spoken once", count(eng.copy(), "Galaxy map") == 1, eng.copy());
        sm.force("Galaxy map");
        sm.drain(1000);
        Thread.sleep(100);
        check("forced read is never suppressed", count(eng.copy(), "Galaxy map") == 2, eng.copy());

        sm.detail("extra detail");
        sm.drain(1000);
        check("detail is silent at normal verbosity", !heard.contains("extra detail"), heard);
        sm.verbosity(SpeechManager.LEVEL_HIGH);
        sm.detail("extra detail");
        sm.drain(1000);
        Thread.sleep(100);
        check("detail is spoken at high verbosity", heard.contains("extra detail"), heard);
        sm.verbosity(SpeechManager.LEVEL_LOW);
        sm.say("normal message");
        sm.important("essential message");
        sm.drain(1000);
        Thread.sleep(100);
        check("low verbosity keeps essential messages only", heard.contains("essential message") && !heard.contains("normal message"), heard);
        sm.verbosity(SpeechManager.LEVEL_NORMAL);
        sm.verbosity(99);
        eq("verbosity is clamped", SpeechManager.LEVEL_HIGH, sm.verbosity());
        sm.verbosity(SpeechManager.LEVEL_NORMAL);

        int before = eng.copy().size();
        sm.repeatLast();
        sm.drain(1000);
        Thread.sleep(100);
        List<String> now = eng.copy();
        check("repeat speaks the last announcement again", now.size() == before + 1 && now.get(now.size()-1).equals("essential message"), now);

        int stops = eng.stops;
        sm.stop();
        sm.drain(1000);
        Thread.sleep(100);
        check("stop reaches the engine", eng.stops == stops + 1, eng.stops);

        sm.muted(true);
        int n = eng.copy().size();
        sm.say("while muted");
        sm.drain(1000);
        Thread.sleep(100);
        check("muted speech reaches no engine", eng.copy().size() == n, eng.copy());
        sm.muted(false);

        eng.failSay = true;
        sm.say("engine throws");
        sm.drain(1000);
        Thread.sleep(100);
        eng.failSay = false;
        sm.say("after failure");
        sm.drain(1000);
        Thread.sleep(150);
        check("speech keeps working after an engine error", eng.copy().contains("after failure"), eng.copy());

        long t0 = System.nanoTime();
        for (int i=0;i<200;i++)
            sm.say("message " + i);
        long ms = (System.nanoTime() - t0) / 1000000;
        check("say() does not block the caller (200 calls in " + ms + " ms)", ms < 500, ms);
        sm.drain(2000);
        check("history is kept and bounded", sm.history().size() <= 100 && sm.lastSpoken().equals("message 199"), sm.lastSpoken());
    }
    static int count(List<String> l, String s) {
        int n = 0;
        for (String x : l)
            if (x.equals(s))
                n++;
        return n;
    }

    static void list() throws Exception {
        List<String> heard = new ArrayList<>();
        SpeechManager.instance().addListener(heard::add);
        final int[] activated = { 0 };
        final int[] value = { 5 };
        AccessList l = new AccessList("Test list", () -> {
            List<AccessItem> items = new ArrayList<>();
            items.add(AccessItem.of("Alpha").onActivate(() -> activated[0]++));
            items.add(AccessItem.of(() -> "Volume " + value[0]).onAdjust(d -> value[0] += d));
            items.add(AccessItem.of("Bravo").enabledWhen(() -> false).onActivate(() -> activated[0] += 100));
            items.add(AccessItem.of("Charlie"));
            return items;
        });
        l.refresh();
        eq("list size", 4, l.size());
        l.handle(Command.NAV_ACTIVATE);
        eq("Enter activates the current item", 1, activated[0]);
        l.handle(Command.NAV_NEXT);
        l.handle(Command.NAV_INCREASE);
        eq("Right arrow adjusts a value", 6, value[0]);
        l.handle(Command.NAV_NEXT);
        l.handle(Command.NAV_ACTIVATE);
        eq("disabled item is not activated", 1, activated[0]);
        l.handle(Command.NAV_LAST);
        eq("End goes to the last item", 3, l.index());
        l.handle(Command.NAV_FIRST);
        eq("Home goes to the first item", 0, l.index());
        l.jumpToLetter('c');
        eq("letter jumps to the matching item", 3, l.index());
        check("position is announced", l.currentSpoken().contains("4 of 4"), l.currentSpoken());

        AccessList empty = new AccessList("Empty", ArrayList::new);
        empty.refresh();
        heard.clear();
        empty.handle(Command.NAV_ACTIVATE);
        SpeechManager.instance().drain(500);
        check("Enter on an empty list says so", heard.contains("Empty list."), heard);
    }

    static void universalSpeechWithoutDll() {
        // On a machine without UniversalSpeech.dll (here: the Linux test machine)
        // init must fail cleanly instead of throwing.
        UniversalSpeechAdapter us = new UniversalSpeechAdapter(true, "auto");
        boolean ok;
        try {
            ok = us.init();
        }
        catch (Throwable t) {
            check("Universal Speech failure is caught", false, t);
            return;
        }
        boolean windows = System.getProperty("os.name", "").toLowerCase().contains("win");
        if (windows) {
            results.add("NOTE Universal Speech on Windows: loaded=" + ok + (ok ? ", engines " + us.engineNames() : ", " + us.loadError()));
            check("Universal Speech loads on Windows when the DLL is on java.library.path", ok, us.loadError());
        }
        else {
            check("Universal Speech reports failure without the DLL", !ok && !us.loadError().isEmpty(), us.loadError());
            check("engine list is empty when not loaded", us.engineNames().isEmpty(), us.engineNames());
        }
    }
}
