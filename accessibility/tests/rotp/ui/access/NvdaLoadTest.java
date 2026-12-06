/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access;

import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import quentinc.UniversalSpeech;

/**
 * Windows only. Checks that Universal Speech loads nvdaControllerClient.dll from
 * its own folder and speaks through it. Run with java.library.path set to a
 * folder that holds UniversalSpeech.dll and the stand-in controller client
 * (accessibility/tests/native/fake-nvda-controller.c) under the name
 * nvdaControllerClient.dll, and with FAKE_NVDA_LOG set to a file. The stand-in
 * reports NVDA as running and writes what it is asked to speak to that file.
 *
 * Usage: NvdaLoadTest <report-file> [label]
 * Exit code 0 when every check passes.
 */
public final class NvdaLoadTest {
    static final List<String> lines = new ArrayList<>();
    static int failures = 0;

    static void check(String name, boolean ok, String info) {
        String s = (ok ? "PASS " : "FAIL ") + name + (info == null ? "" : " -- " + info);
        lines.add(s);
        System.out.println(s);
        if (!ok)
            failures++;
    }
    public static void main(String[] args) throws Exception {
        String label = args.length > 1 ? args[1] : "UniversalSpeech.dll";
        lines.add("NVDA controller client loading test, " + label);
        String log = System.getenv("FAKE_NVDA_LOG");
        check("FAKE_NVDA_LOG is set", log != null && !log.isEmpty(), log);
        Path logFile = Paths.get(log == null ? "fake-nvda.log" : log);
        Files.deleteIfExists(logFile);

        List<String> names = new ArrayList<>();
        String n;
        for (int i=0; i<64 && (n = UniversalSpeech.getString(UniversalSpeech.ENGINE+i)) != null; i++)
            names.add(n);
        int nvda = names.indexOf("NVDA");
        check("Universal Speech knows the NVDA engine", nvda >= 0, names.toString());
        boolean available = nvda >= 0 && UniversalSpeech.getValue(UniversalSpeech.ENGINE_AVAILABLE + nvda) != 0;
        check("NVDA reported as available (controller client found and loaded)", available, null);

        String text = "Remnants test message";
        boolean said = UniversalSpeech.say(text, true);
        int used = UniversalSpeech.getValue(UniversalSpeech.ENGINE);
        String usedName = used >= 0 && used < names.size() ? names.get(used) : String.valueOf(used);
        check("speech goes to NVDA", "NVDA".equals(usedName), "engine used: " + usedName + ", say returned " + said);
        String got = Files.exists(logFile) ? new String(Files.readAllBytes(logFile), StandardCharsets.UTF_8) : "";
        check("the controller client received the text", got.contains("speak: " + text), got.trim().isEmpty() ? "nothing received" : got.trim());

        lines.add(failures == 0 ? "All checks passed." : failures + " check(s) failed.");
        if (args.length > 0)
            try (PrintWriter w = new PrintWriter(args[0], "UTF-8")) {
                for (String s : lines)
                    w.println(s);
            }
        System.exit(failures == 0 ? 0 : 1);
    }
}
