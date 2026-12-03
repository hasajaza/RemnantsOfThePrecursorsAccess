/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.screens;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Moves a string option to the previous or next value of its option list, wrapping around. */
final class OptionCycle {
    private OptionCycle() { }
    static void step(Supplier<List<String>> options, Supplier<String> get, Consumer<String> set, int dir) {
        List<String> opts = options.get();
        if (opts == null || opts.isEmpty())
            return;
        int i = opts.indexOf(get.get());
        int n = opts.size();
        int next = i < 0 ? 0 : ((i + dir) % n + n) % n;
        set.accept(opts.get(next));
    }
}
