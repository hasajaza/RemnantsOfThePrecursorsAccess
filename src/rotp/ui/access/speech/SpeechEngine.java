/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.speech;

/**
 * A low-level speech output back end. All methods are only ever called
 * from the single speech worker thread owned by {@link SpeechManager},
 * so implementations do not need to be thread-safe (this matters for the
 * COM objects used by Universal Speech for JAWS and SAPI).
 */
public interface SpeechEngine {
    /** Human-readable name for logs and the status announcement. */
    String name();
    /** Prepare the engine. Returns false if it cannot be used. */
    boolean init();
    /** Speak text, optionally interrupting speech already in progress. */
    boolean say(String text, boolean interrupt);
    /** Show text on a braille display if the engine supports it. */
    default boolean braille(String text) { return false; }
    /** Stop speech immediately. */
    boolean stop();
    /** Name of the screen reader or synthesizer actually in use right now. */
    default String activeOutputName() { return name(); }
    /** Release resources at exit. */
    default void shutdown() { }
}
