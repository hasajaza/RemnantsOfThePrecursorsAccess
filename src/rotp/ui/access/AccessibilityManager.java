/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access;

import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import rotp.Rotp;
import rotp.ui.access.speech.SpeechManager;
import rotp.ui.access.game.GameScreens;
import rotp.ui.access.game.GameStatusAccessibility;
import rotp.ui.access.game.TurnSummary;

/**
 * Entry point of the accessibility layer.
 *
 * Design:
 * - One KeyEventDispatcher sees every key before the game. Keys bound to
 *   an accessibility command that the current screen uses are consumed;
 *   everything else goes to the original game code unchanged. After a key
 *   reaches the game, the current screen is told so it can announce what
 *   the game changed (for example the newly selected colony).
 * - A Swing timer polls which screen is visible (game panel, glass-pane
 *   dialog or galaxy-map overlay) about seven times a second and announces
 *   changes. Polling avoids hooking dozens of places in the game where
 *   screens are switched, including switches made by the turn thread.
 * - Modal accessible menus can be pushed on top of any screen.
 */
public final class AccessibilityManager {
    private static final AccessibilityManager instance = new AccessibilityManager();
    public static AccessibilityManager instance() { return instance; }

    /** Maps the visible game state to an accessibility screen. */
    public interface ScreenResolver {
        AccessScreen resolve();
    }

    private AccessibilitySettings settings = new AccessibilitySettings();
    private ScreenResolver resolver;
    private final List<AccessMenu> menus = new ArrayList<>();
    private AccessScreen currentScreen;
    private Timer timer;
    private boolean started = false;
    private Map<KeyBinding, List<Command>> keyMap = new HashMap<>();

    // key-press bookkeeping so releases/typed events of consumed keys are consumed too
    private boolean swallowTyped = false;
    private int swallowReleaseCode = -1;

    // text input mode
    private StringBuilder textBuffer;
    private String textPrompt;
    private Consumer<String> textDone;
    private Runnable textCancel;
    private boolean textUntouched;

    // key capture mode (rebinding)
    private Consumer<KeyBinding> keyCapture;

    // turn processing
    private TurnSummary turnSummary;
    private String lastTurnSummaryText = "";

    private AccessibilityManager() { }

    /** Set with -Drotp.access.debug=true: print errors that the layer otherwise hides from the player. */
    public static final boolean DEBUG = Boolean.getBoolean("rotp.access.debug");
    private static int errorCount = 0;
    public static int errorCount() { return errorCount; }
    public static void report(Throwable t) {
        errorCount++;
        if (DEBUG) {
            System.err.println("[accessibility] internal error: " + t);
            t.printStackTrace();
        }
    }

    public AccessibilitySettings settings() { return settings; }
    public AccessScreen currentScreen()     { return currentScreen; }
    public boolean menuOpen()               { return !menus.isEmpty(); }
    public AccessMenu topMenu()             { return menus.isEmpty() ? null : menus.get(menus.size()-1); }
    public boolean textInputActive()        { return textBuffer != null; }
    public String lastTurnSummary()         { return lastTurnSummaryText; }

    /** Start with settings from accessibility.ini next to the jar. Called once from Rotp.main. */
    public static void startGame() {
        try {
            File f = new File(Rotp.jarPath(), AccessibilitySettings.FILE_NAME);
            AccessibilitySettings s = AccessibilitySettings.load(f);
            File log = s.speechLog ? new File(Rotp.jarPath(), "accessibility-speech.log") : null;
            instance.mainWindow(() -> SwingUtilities.getWindowAncestor(rotp.ui.RotPUI.instance()));
            instance.start(s, new GameScreens(), log, null);
        }
        catch (Throwable t) {
            AccessibilityManager.report(t);
            System.err.println("Accessibility layer failed to start: " + t);
            t.printStackTrace();
        }
    }
    /** Start the layer. Also used by tests with a recording speech engine. */
    public synchronized void start(AccessibilitySettings s, ScreenResolver r, File speechLog,
            rotp.ui.access.speech.SpeechEngine engineOverride) {
        if (started)
            return;
        started = true;
        settings = s;
        resolver = r;
        rebuildKeyMap();
        SpeechManager sm = SpeechManager.instance();
        sm.verbosity(s.verbosity);
        sm.braille(s.braille);
        if (!s.enabled)
            return;
        sm.start(s.useUniversalSpeech, s.sapiWhenNoScreenReader, s.preferredEngine,
                s.powershellFallback, speechLog, engineOverride);
        sm.important("Remnants of the Precursors, accessibility mod. Press F1 for keyboard help.");
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(dispatcher);
        timer = new Timer(150, e -> tick());
        timer.setRepeats(true);
        timer.start();
    }
    public boolean enabled() { return settings.enabled; }

    public void rebuildKeyMap() {
        Map<KeyBinding, List<Command>> m = new HashMap<>();
        for (Command c : Command.values()) {
            KeyBinding k = settings.key(c);
            if (k == null)
                continue;
            m.computeIfAbsent(k, x -> new ArrayList<>()).add(c);
        }
        keyMap = m;
    }
    public Map<Command, KeyBinding> bindings() {
        Map<Command, KeyBinding> m = new EnumMap<>(Command.class);
        for (Command c : Command.values())
            m.put(c, settings.key(c));
        return m;
    }
    public String keyName(Command c) {
        KeyBinding k = settings.key(c);
        return k == null ? "unassigned" : k.spoken();
    }

    // ------------------------------------------------------------------
    // screen tracking
    // ------------------------------------------------------------------
    private AccessScreen resolveBase() {
        if (resolver == null)
            return null;
        try {
            return resolver.resolve();
        }
        catch (Throwable t) {
            AccessibilityManager.report(t);
            return null;
        }
    }
    private AccessScreen resolveScreen() {
        if (!menus.isEmpty())
            return menus.get(menus.size()-1);
        return baseScreen;
    }
    private AccessScreen baseScreen;
    /** Periodic check, runs on the Swing thread. Public for tests. */
    public void tick() {
        try {
            AccessScreen base = resolveBase();
            if (base != baseScreen) {
                AccessScreen old = baseScreen;
                baseScreen = base;
                // the game moved to another screen underneath any open menu
                while (!menus.isEmpty()) {
                    AccessMenu m = menus.remove(menus.size()-1);
                    safe(m::closed);
                }
                currentScreen = base;
                if (old != null)
                    safe(old::onHide);
                if (base != null) {
                    safe(base::onShow);
                    base.resetStateKey();
                    if (!suppressAnnouncements())
                        safe(base::announce);
                }
                return;
            }
            currentScreen = resolveScreen();
            AccessScreen s = currentScreen;
            if (s != null) {
                safe(s::poll);
                if (s.checkStateChange() && !suppressAnnouncements())
                    safe(s::onStateChanged);
            }
        }
        catch (Throwable t) {
            AccessibilityManager.report(t);
            // never let the accessibility layer break the game
        }
    }
    /** During turn processing the map is re-selected many times; stay quiet. */
    private boolean suppressAnnouncements() {
        return turnInProgress() && currentScreen != null && currentScreen.quietDuringTurn();
    }
    private static boolean turnInProgress() {
        try {
            return rotp.model.game.GameSession.instance().performingTurn();
        }
        catch (Throwable t) {
            AccessibilityManager.report(t);
            return false;
        }
    }
    private static void safe(Runnable r) {
        try { r.run(); } catch (Throwable t) { AccessibilityManager.report(t); }
    }

    // ------------------------------------------------------------------
    // turns
    // ------------------------------------------------------------------
    /** Hook: called by GameSession.nextTurn() before the turn thread starts. */
    public static void beforeNextTurn() {
        if (!instance.started || !instance.settings.enabled)
            return;
        try {
            instance.turnSummary = TurnSummary.snapshot();
            SpeechManager.instance().important("Ending turn. Processing.");
        }
        catch (Throwable t) {
            AccessibilityManager.report(t);
            instance.turnSummary = null;
        }
    }
    /** Hook: called at the very end of turn processing (turn thread). */
    public static void afterNextTurn() {
        if (!instance.started || !instance.settings.enabled)
            return;
        final TurnSummary before = instance.turnSummary;
        instance.turnSummary = null;
        SwingUtilities.invokeLater(() -> {
            try {
                String text = TurnSummary.describe(before);
                instance.lastTurnSummaryText = text;
                if (instance.settings.turnSummary)
                    SpeechManager.instance().say(text, SpeechManager.LEVEL_LOW, false, true);
            }
            catch (Throwable t) { AccessibilityManager.report(t); }
        });
    }

    // ------------------------------------------------------------------
    // menus and text input
    // ------------------------------------------------------------------
    public void openMenu(AccessMenu m) {
        menus.add(m);
        currentScreen = m;
        m.list().refresh();
        m.resetStateKey();
        SpeechManager.instance().say(joinSentence(m.name(), m.summary()));
    }
    /** "Title. text", without doubling the punctuation when the title already ends a sentence. */
    static String joinSentence(String a, String b) {
        if (a == null || a.isEmpty())
            return b == null ? "" : b;
        if (b == null || b.isEmpty())
            return a;
        char last = a.charAt(a.length()-1);
        return (last == '.' || last == '?' || last == '!' || last == ':') ? a + " " + b : a + ". " + b;
    }
    public void closeMenu(AccessMenu m) { closeMenu(m, true); }
    public void closeMenu(AccessMenu m, boolean announce) {
        menus.remove(m);
        m.closed();
        AccessScreen s = resolveScreen();
        currentScreen = s;
        if (s != null) {
            s.resetStateKey();
            if (announce) {
                if (s instanceof AccessMenu)
                    SpeechManager.instance().say(joinSentence(s.name(), s.summary()));
                else
                    SpeechManager.instance().say("Closed. " + s.selection());
            }
        }
    }
    public void closeAllMenus() {
        while (!menus.isEmpty())
            closeMenu(menus.get(menus.size()-1), false);
    }
    /** Start typing text; Enter calls done, Escape calls cancel. */
    public void startTextInput(String prompt, String initial, Consumer<String> done, Runnable cancel) {
        textPrompt = prompt;
        textBuffer = new StringBuilder(initial == null ? "" : initial);
        textDone = done;
        textCancel = cancel;
        textUntouched = textBuffer.length() > 0;
        String cur = textBuffer.length() == 0 ? "empty" : textBuffer.toString();
        SpeechManager.instance().say(prompt + ". Edit field, current text " + cur
                + (textUntouched ? ". Typing replaces it; Backspace edits it" : "")
                + ". Enter accepts, Escape cancels.");
    }
    private boolean handleTextInputKey(KeyEvent e) {
        int id = e.getID();
        if (id == KeyEvent.KEY_TYPED) {
            char ch = e.getKeyChar();
            if (ch >= 32 && ch != 127 && !e.isControlDown() && !e.isAltDown()) {
                if (textUntouched)
                    textBuffer.setLength(0);
                textUntouched = false;
                textBuffer.append(ch);
                SpeechManager.instance().say(ch == ' ' ? "space" : String.valueOf(ch));
            }
            return true;
        }
        if (id != KeyEvent.KEY_PRESSED)
            return true;
        switch (e.getKeyCode()) {
            case KeyEvent.VK_ENTER: {
                String result = textBuffer.toString().trim();
                Consumer<String> d = textDone;
                endTextInput();
                if (d != null)
                    d.accept(result);
                return true;
            }
            case KeyEvent.VK_ESCAPE: {
                Runnable c = textCancel;
                endTextInput();
                SpeechManager.instance().say("Cancelled.");
                if (c != null)
                    c.run();
                return true;
            }
            case KeyEvent.VK_BACK_SPACE:
                textUntouched = false;
                if (textBuffer.length() > 0) {
                    char removed = textBuffer.charAt(textBuffer.length()-1);
                    textBuffer.setLength(textBuffer.length()-1);
                    SpeechManager.instance().say("deleted " + (removed == ' ' ? "space" : String.valueOf(removed)));
                }
                else
                    SpeechManager.instance().say("empty");
                return true;
            case KeyEvent.VK_UP:
            case KeyEvent.VK_DOWN:
            case KeyEvent.VK_F3:
                SpeechManager.instance().force(textPrompt + ": " + (textBuffer.length() == 0 ? "empty" : textBuffer.toString()));
                return true;
            case KeyEvent.VK_F4:
                SpeechManager.instance().stop();
                return true;
            default:
                return true;
        }
    }
    private void endTextInput() {
        textBuffer = null;
        textDone = null;
        textCancel = null;
        textPrompt = null;
    }
    /** Capture the next key combination (used to rebind commands). */
    public void captureKey(Consumer<KeyBinding> c) {
        keyCapture = c;
        SpeechManager.instance().say("Press the new key combination, or Escape to cancel.");
    }

    // ------------------------------------------------------------------
    // keyboard
    // ------------------------------------------------------------------
    private final KeyEventDispatcher dispatcher = this::dispatch;

    /** Returns true if the event was consumed by the accessibility layer. Public for tests. */
    public boolean dispatch(KeyEvent e) {
        if (!settings.enabled)
            return false;
        try {
            if (!fromMainWindow(e))
                return false;
            if (textBuffer != null)
                return handleTextInputKey(e);
            int id = e.getID();
            if (id == KeyEvent.KEY_TYPED) {
                if (swallowTyped)
                    return true;
                AccessMenu m = topMenu();
                if (m != null) {
                    m.handleTyped(e.getKeyChar());
                    return true;
                }
                return false;
            }
            if (id == KeyEvent.KEY_RELEASED) {
                if (e.getKeyCode() == swallowReleaseCode) {
                    swallowReleaseCode = -1;
                    swallowTyped = false;
                    return true;
                }
                return menuOpen();
            }
            if (id != KeyEvent.KEY_PRESSED)
                return false;
            swallowTyped = false;
            KeyBinding kb = KeyBinding.of(e);
            if (kb.isModifierOnly())
                return menuOpen();
            if (keyCapture != null) {
                Consumer<KeyBinding> c = keyCapture;
                keyCapture = null;
                if (kb.keyCode == KeyEvent.VK_ESCAPE && !kb.ctrl && !kb.shift && !kb.alt)
                    SpeechManager.instance().say("Cancelled.");
                else
                    c.accept(kb);
                consumed(e);
                return true;
            }
            if (handlePressed(kb, e)) {
                consumed(e);
                return true;
            }
            if (menuOpen()) {
                // modal: the game must not react while a menu is open
                swallowTyped = false;
                return true;
            }
            // the game will process this key; tell the screen afterwards
            final AccessScreen s = currentScreen;
            if (s != null) {
                final KeyEvent ev = e;
                SwingUtilities.invokeLater(() -> {
                    try { s.afterGameKey(ev); } catch (Throwable t) { AccessibilityManager.report(t); }
                });
            }
            return false;
        }
        catch (Throwable t) {
            AccessibilityManager.report(t);
            return false;
        }
    }
    /** Main game window; keys typed in other windows (file choosers, error dialogs) are left alone. */
    private java.util.function.Supplier<java.awt.Window> mainWindow;
    public void mainWindow(java.util.function.Supplier<java.awt.Window> w) { mainWindow = w; }
    private boolean fromMainWindow(KeyEvent e) {
        if (mainWindow == null || e.getComponent() == null)
            return true;
        java.awt.Window main = mainWindow.get();
        if (main == null)
            return true;
        java.awt.Component c = e.getComponent();
        java.awt.Window w = c instanceof java.awt.Window ? (java.awt.Window) c : SwingUtilities.getWindowAncestor(c);
        return w == null || w == main;
    }
    private void consumed(KeyEvent e) {
        swallowTyped = true;
        swallowReleaseCode = e.getKeyCode();
        e.consume();
    }
    private boolean handlePressed(KeyBinding kb, KeyEvent e) {
        List<Command> cmds = keyMap.get(kb);
        if (cmds == null)
            return false;
        // make sure the current screen is up to date before using it
        if (resolveBase() != baseScreen)
            tick();
        AccessScreen s = resolveScreen();
        currentScreen = s;
        for (Command c : cmds) {
            if (c.scope == Command.Scope.GLOBAL) {
                if (handleGlobal(c))
                    return true;
            }
            else if (s != null) {
                boolean used;
                try {
                    used = s.handleCommand(c, e);
                }
                catch (Throwable t) {
            AccessibilityManager.report(t);
                    SpeechManager.instance().say("That did not work.");
                    used = true;
                }
                if (used)
                    return true;
            }
        }
        return false;
    }
    private boolean handleGlobal(Command c) {
        SpeechManager sm = SpeechManager.instance();
        AccessScreen s = currentScreen;
        switch (c) {
            case HELP:
                AccessibilityHelp.open(s);
                return true;
            case READ_SCREEN:
                if (s == null)
                    sm.force("No screen information available.");
                else {
                    String sum = s.summary();
                    sm.force(s.name() + (sum == null || sum.isEmpty() ? "" : ". " + sum));
                }
                return true;
            case REPEAT:
                sm.repeatLast();
                return true;
            case STOP_SPEECH:
                sm.stop();
                return true;
            case STATUS:
                sm.force(GameStatusAccessibility.describe());
                return true;
            case ACTIONS: {
                if (s == null) {
                    sm.force("No actions.");
                    return true;
                }
                List<String> acts = s.actions();
                StringBuilder sb = new StringBuilder("Available actions. ");
                for (String a : acts)
                    sb.append(a).append(". ");
                sb.append("Global: F1 help, Shift F1 game help pages, F2 screen, F3 repeat, F4 stop, F5 status, F6 actions, F7 selection, F8 details.");
                sm.force(sb.toString());
                return true;
            }
            case SELECTION:
                sm.force(s == null ? "Nothing selected." : s.selection());
                return true;
            case CONTEXT:
                sm.force(s == null ? "No details." : s.context());
                return true;
            case GAME_HELP:
                openGameHelp();
                return true;
            case SETTINGS:
                AccessibilitySettingsMenu.open();
                return true;
            case HISTORY:
                openHistory();
                return true;
            case VERBOSITY: {
                int v = (sm.verbosity() + 1) % 3;
                sm.verbosity(v);
                settings.verbosity = v;
                settings.save();
                sm.force("Verbosity " + AccessibilitySettings.verbosityName(v));
                return true;
            }
            case MUTE:
                if (sm.muted()) {
                    sm.muted(false);
                    sm.force("Speech on.");
                }
                else {
                    sm.force("Speech off. Press " + keyName(Command.MUTE) + " to turn it back on.");
                    // let the message finish before muting
                    Timer t = new Timer(2500, ev -> sm.muted(true));
                    t.setRepeats(false);
                    t.start();
                }
                return true;
            case TURN_SUMMARY:
                sm.force(lastTurnSummaryText.isEmpty() ? "No turn summary yet. " + GameStatusAccessibility.alerts() : lastTurnSummaryText);
                return true;
            default:
                return false;
        }
    }
    /**
     * Sends F1 to the game, which opens its help pages on the galaxy map,
     * colonies, systems, fleets, races, research and ship design screens.
     * The help is then read by HelpScreen.
     */
    private void openGameHelp() {
        if (rotp.ui.RotPUI.instance().glassPane() instanceof rotp.ui.game.HelpUI) {
            SpeechManager.instance().force("The game's help is already open. Press Enter for the next page, or Escape to close it.");
            return;
        }
        rotp.ui.access.game.GameKeys.press(KeyEvent.VK_F1);
        SwingUtilities.invokeLater(() -> {
            if (!(rotp.ui.RotPUI.instance().glassPane() instanceof rotp.ui.game.HelpUI))
                SpeechManager.instance().force("The game has no help pages for this screen.");
        });
    }
    private void openHistory() {
        final List<String> h = SpeechManager.instance().history();
        AccessMenu m = new AccessMenu("Speech history, newest first", () -> {
            List<AccessItem> items = new ArrayList<>();
            for (int i=h.size()-1;i>=0;i--)
                items.add(AccessItem.of(h.get(i)));
            return items;
        });
        openMenu(m);
    }
}
