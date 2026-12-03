/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access;

import java.io.File;

/** Build helper: writes accessibility.ini with the default settings into the given folder. */
public class WriteDefaultSettings {
    public static void main(String[] args) {
        File f = new File(args.length > 0 ? args[0] : ".", AccessibilitySettings.FILE_NAME);
        if (f.exists() && !f.delete())
            throw new IllegalStateException("cannot replace " + f);
        AccessibilitySettings s = AccessibilitySettings.load(f);
        if (!s.save())
            throw new IllegalStateException("cannot write " + f);
        System.out.println("Wrote " + f);
    }
}
