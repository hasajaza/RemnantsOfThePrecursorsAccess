/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.speech;

import java.util.ArrayList;
import java.util.List;
import quentinc.UniversalSpeech;

/**
 * Speech through the official Universal Speech library
 * (https://github.com/qtnc/UniversalSpeech), using its Java class
 * quentinc.UniversalSpeech and the native UniversalSpeech.dll.
 *
 * Universal Speech detects the running screen reader itself, in this
 * order: JAWS, Window-Eyes, NVDA, System Access, Supernova, ZoomText,
 * ZDSR, Cobra, Narrator and finally SAPI 5 (only if native speech is
 * enabled). NVDA additionally needs nvdaControllerClient.dll next to
 * UniversalSpeech.dll; JAWS is driven through its COM API and needs
 * no extra file.
 *
 * The class quentinc.UniversalSpeech calls System.loadLibrary in its
 * static initializer. If the DLL is missing or is the wrong architecture
 * that throws UnsatisfiedLinkError (and later NoClassDefFoundError); both
 * are caught here so the game keeps running.
 */
public class UniversalSpeechAdapter implements SpeechEngine {
    private final boolean allowSapi;
    private final String preferredEngine;
    private boolean loaded = false;
    private String loadError = "";

    public UniversalSpeechAdapter(boolean allowSapi, String preferredEngine) {
        this.allowSapi = allowSapi;
        this.preferredEngine = preferredEngine == null ? "auto" : preferredEngine.trim();
    }
    @Override
    public String name() { return "Universal Speech"; }
    public String loadError() { return loadError; }

    @Override
    public boolean init() {
        try {
            // touching the class runs System.loadLibrary("UniversalSpeech")
            UniversalSpeech.setValue(UniversalSpeech.ENABLE_NATIVE_SPEECH, allowSapi);
            loaded = true;
            applyPreferredEngine();
            return true;
        }
        catch (Throwable t) {
            // UnsatisfiedLinkError, NoClassDefFoundError, SecurityException...
            loaded = false;
            loadError = t.toString();
            return false;
        }
    }
    private void applyPreferredEngine() {
        if (preferredEngine.isEmpty() || preferredEngine.equalsIgnoreCase("auto"))
            return;
        List<String> names = engineNames();
        for (int i=0; i<names.size(); i++) {
            if (names.get(i).equalsIgnoreCase(preferredEngine)) {
                UniversalSpeech.setValue(UniversalSpeech.ENGINE, i);
                return;
            }
        }
    }
    /** Names of all engines this build of Universal Speech supports. */
    public List<String> engineNames() {
        List<String> names = new ArrayList<>();
        if (!loaded)
            return names;
        try {
            String n;
            for (int i=0; i<64 && (n = UniversalSpeech.getString(UniversalSpeech.ENGINE+i)) != null; i++)
                names.add(n);
        }
        catch (Throwable t) { }
        return names;
    }
    /** Names of the engines currently reported as available. */
    public List<String> availableEngines() {
        List<String> avail = new ArrayList<>();
        List<String> names = engineNames();
        for (int i=0;i<names.size();i++) {
            try {
                if (UniversalSpeech.getValue(UniversalSpeech.ENGINE_AVAILABLE+i) != 0)
                    avail.add(names.get(i));
            }
            catch (Throwable t) { }
        }
        return avail;
    }
    @Override
    public String activeOutputName() {
        if (!loaded)
            return "none";
        try {
            int idx = UniversalSpeech.getValue(UniversalSpeech.ENGINE);
            if (idx < 0)
                return "none";
            String n = UniversalSpeech.getString(UniversalSpeech.ENGINE+idx);
            return n == null ? "none" : n;
        }
        catch (Throwable t) {
            return "none";
        }
    }
    /** True when Universal Speech found a usable output (screen reader or SAPI). */
    public boolean hasOutput() {
        String n = activeOutputName();
        // Narrator is detected but Universal Speech cannot speak through it
        return !n.equals("none") && !n.equalsIgnoreCase("Narrator");
    }
    @Override
    public boolean say(String text, boolean interrupt) {
        if (!loaded)
            return false;
        try {
            return UniversalSpeech.say(text, interrupt);
        }
        catch (Throwable t) {
            return false;
        }
    }
    @Override
    public boolean braille(String text) {
        if (!loaded)
            return false;
        try {
            return UniversalSpeech.braille(text);
        }
        catch (Throwable t) {
            return false;
        }
    }
    @Override
    public boolean stop() {
        if (!loaded)
            return false;
        try {
            return UniversalSpeech.stop();
        }
        catch (Throwable t) {
            return false;
        }
    }
}
