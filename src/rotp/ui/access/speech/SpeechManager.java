/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.speech;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.function.Consumer;

/**
 * Central speech output for the accessibility layer.
 *
 * - Every call is non-blocking: text is put on a queue and spoken by one
 *   dedicated daemon thread, so the game's Swing thread and turn thread
 *   never wait for a screen reader.
 * - All native Universal Speech calls happen on that one thread (JAWS and
 *   SAPI are COM objects bound to the thread that created them).
 * - Duplicate suppression, history, repeat-last and stop are handled here.
 * - Verbosity filtering: each announcement has a level; it is only spoken
 *   if the user's verbosity is at least that level.
 *
 * Engine chain, decided once at start-up on the speech thread:
 *   1. Universal Speech (JAWS, NVDA, other screen readers, then SAPI 5)
 *   2. PowerShell/System.Speech SAPI fallback if the DLL cannot load
 *   3. silent (text still goes to the history, log file and listeners)
 */
public final class SpeechManager {
    public static final int LEVEL_LOW = 0;     // essential: always spoken
    public static final int LEVEL_NORMAL = 1;  // selections, confirmations
    public static final int LEVEL_HIGH = 2;    // extra detail

    private static final SpeechManager instance = new SpeechManager();
    public static SpeechManager instance() { return instance; }

    private static final int HISTORY_SIZE = 100;
    private static final long DUPLICATE_WINDOW_MS = 400;
    private static final String STOP_TOKEN = "\u0000STOP";

    private final LinkedBlockingDeque<Request> queue = new LinkedBlockingDeque<>();
    private final LinkedList<String> history = new LinkedList<>();
    private final List<Consumer<String>> listeners = new CopyOnWriteArrayList<>();

    private volatile SpeechEngine engine;
    private volatile String engineDescription = "not started";
    private volatile boolean started = false;
    private volatile boolean muted = false;
    private volatile int verbosity = LEVEL_NORMAL;
    private volatile boolean braille = true;
    private volatile String lastSpoken = "";
    private volatile long lastSpokenMs = 0;
    private PrintWriter logWriter;
    private Thread worker;

    private static class Request {
        final String text;
        final boolean interrupt;
        Request(String t, boolean i) { text = t; interrupt = i; }
    }

    private SpeechManager() { }

    /**
     * Start the speech thread. Safe to call more than once (later calls are
     * ignored). If {@code engineOverride} is non-null it is used instead of
     * the normal chain (used by automated tests).
     */
    public synchronized void start(final boolean useUniversalSpeech, final boolean allowSapi,
            final String preferredEngine, final boolean useFallback, final File logFile,
            final SpeechEngine engineOverride) {
        if (started)
            return;
        started = true;
        if (logFile != null) {
            try {
                logWriter = new PrintWriter(new OutputStreamWriter(new FileOutputStream(logFile, true), StandardCharsets.UTF_8), true);
            }
            catch (Exception e) {
                logWriter = null;
            }
        }
        worker = new Thread(() -> {
            initEngine(useUniversalSpeech, allowSapi, preferredEngine, useFallback, engineOverride);
            runLoop();
        }, "Accessibility speech");
        worker.setDaemon(true);
        worker.start();
    }
    private void initEngine(boolean useUS, boolean allowSapi, String preferred, boolean useFallback, SpeechEngine override) {
        if (override != null) {
            override.init();
            engine = override;
            engineDescription = override.name();
            log("Speech engine: " + engineDescription);
            return;
        }
        if (useUS) {
            UniversalSpeechAdapter us = new UniversalSpeechAdapter(allowSapi, preferred);
            if (us.init()) {
                engine = us;
                engineDescription = "Universal Speech, output: " + us.activeOutputName();
                log("Universal Speech loaded. Engines: " + us.engineNames() + ". Available: "
                    + us.availableEngines() + ". Active: " + us.activeOutputName());
                return;
            }
            log("Universal Speech could not be loaded: " + us.loadError());
        }
        if (useFallback) {
            SapiFallbackEngine sapi = new SapiFallbackEngine();
            if (sapi.init()) {
                engine = sapi;
                engineDescription = sapi.name();
                log("Using SAPI fallback speech");
                return;
            }
        }
        engine = null;
        engineDescription = "none (silent)";
        log("No speech engine available; announcements are only logged");
    }
    private void runLoop() {
        while (true) {
            Request r;
            try {
                r = queue.take();
            }
            catch (InterruptedException e) {
                return;
            }
            SpeechEngine e = engine;
            try {
                if (r.text == STOP_TOKEN) {
                    if (e != null)
                        e.stop();
                    continue;
                }
                if (e != null && !muted) {
                    e.say(r.text, r.interrupt);
                    if (braille)
                        e.braille(r.text);
                }
            }
            catch (Throwable t) {
                log("Speech error: " + t);
            }
        }
    }

    // ---------------------------------------------------------------
    // configuration
    // ---------------------------------------------------------------
    public void verbosity(int v)        { verbosity = Math.max(LEVEL_LOW, Math.min(LEVEL_HIGH, v)); }
    public int verbosity()              { return verbosity; }
    public void braille(boolean b)      { braille = b; }
    public boolean muted()              { return muted; }
    public void muted(boolean b)        { muted = b; if (b) stop(); }
    public String engineDescription() {
        SpeechEngine e = engine;
        if (e instanceof UniversalSpeechAdapter)
            return "Universal Speech, output: " + e.activeOutputName();
        return engineDescription;
    }
    public boolean ready()              { return engine != null; }
    public void addListener(Consumer<String> l)    { listeners.add(l); }
    public void removeListener(Consumer<String> l) { listeners.remove(l); }

    // ---------------------------------------------------------------
    // speaking
    // ---------------------------------------------------------------
    /** Speak at normal level, interrupting earlier speech. */
    public void say(String text)                       { say(text, LEVEL_NORMAL, true, false); }
    /** Speak an essential message (spoken even at low verbosity). */
    public void important(String text)                 { say(text, LEVEL_LOW, true, false); }
    /** Speak an essential message after anything already queued. */
    public void importantQueued(String text)           { say(text, LEVEL_LOW, false, false); }
    /** Speak detail that is only wanted at high verbosity. */
    public void detail(String text)                    { say(text, LEVEL_HIGH, false, false); }
    /** Speak regardless of duplicate suppression (used by explicit read commands). */
    public void force(String text)                     { say(text, LEVEL_LOW, true, true); }

    public void say(String text, int level, boolean interrupt, boolean forced) {
        if (text == null)
            return;
        String clean = clean(text);
        if (clean.isEmpty())
            return;
        if (level > verbosity)
            return;
        long now = System.currentTimeMillis();
        synchronized (this) {
            if (!forced && clean.equals(lastSpoken) && (now - lastSpokenMs) < DUPLICATE_WINDOW_MS)
                return;
            lastSpoken = clean;
            lastSpokenMs = now;
            history.addLast(clean);
            while (history.size() > HISTORY_SIZE)
                history.removeFirst();
        }
        log(clean);
        for (Consumer<String> l : listeners) {
            try { l.accept(clean); } catch (Throwable t) { }
        }
        if (interrupt)
            queue.clear();
        queue.offer(new Request(clean, interrupt));
    }
    /** Repeat the last announcement. */
    public void repeatLast() {
        String last;
        synchronized (this) {
            last = history.isEmpty() ? "" : history.getLast();
        }
        if (last.isEmpty())
            last = "Nothing to repeat.";
        queue.clear();
        queue.offer(new Request(last, true));
        for (Consumer<String> l : listeners) {
            try { l.accept(last); } catch (Throwable t) { }
        }
    }
    /** Stop speaking immediately and drop anything queued. */
    public void stop() {
        queue.clear();
        queue.offer(new Request(STOP_TOKEN, true));
    }
    public synchronized List<String> history() { return new ArrayList<>(history); }
    public synchronized String lastSpoken()    { return history.isEmpty() ? "" : history.getLast(); }
    /** Wait until the queue is empty (for tests). */
    public void drain(long maxMs) {
        long end = System.currentTimeMillis() + maxMs;
        while (!queue.isEmpty() && System.currentTimeMillis() < end) {
            try { Thread.sleep(10); } catch (InterruptedException e) { return; }
        }
    }

    /** Normalise whitespace and remove characters screen readers read badly. */
    public static String clean(String s) {
        if (s == null)
            return "";
        StringBuilder sb = new StringBuilder(s.length());
        boolean space = false;
        for (int i=0;i<s.length();i++) {
            char c = s.charAt(i);
            if (c == '^' || c == '|' || Character.isWhitespace(c) || Character.isISOControl(c)) {
                if (!space && sb.length() > 0)
                    sb.append(' ');
                space = true;
            }
            else {
                sb.append(c);
                space = false;
            }
        }
        return sb.toString().trim();
    }
    private static final SimpleDateFormat TS = new SimpleDateFormat("HH:mm:ss.SSS");
    private void log(String s) {
        PrintWriter w = logWriter;
        if (w != null) {
            synchronized (TS) {
                w.println(TS.format(new Date()) + "  " + s);
            }
        }
    }
    public void shutdown() {
        SpeechEngine e = engine;
        if (e != null)
            e.shutdown();
    }
}
