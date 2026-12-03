/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access.speech;

import java.io.BufferedWriter;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

/**
 * Last-resort speech used only when UniversalSpeech.dll cannot be loaded
 * at all (missing, blocked by antivirus, wrong architecture). It starts one
 * hidden Windows PowerShell process that uses the .NET System.Speech
 * synthesizer (SAPI 5, present on every Windows 10/11 installation) and
 * feeds it lines on standard input. One line = one announcement; the
 * special line "__STOP__" cancels speech.
 */
public class SapiFallbackEngine implements SpeechEngine {
    private Process process;
    private BufferedWriter writer;

    private static final String SCRIPT =
        "[Console]::InputEncoding = [System.Text.Encoding]::UTF8;" +
        "Add-Type -AssemblyName System.Speech;" +
        "$s = New-Object System.Speech.Synthesis.SpeechSynthesizer;" +
        "$in = [Console]::In;" +
        "while(($l = $in.ReadLine()) -ne $null) {" +
        "  if ($l -eq '__STOP__') { $s.SpeakAsyncCancelAll(); continue }" +
        "  if ($l.StartsWith('__I__')) { $s.SpeakAsyncCancelAll(); $l = $l.Substring(5) }" +
        "  if ($l.Length -gt 0) { [void]$s.SpeakAsync($l) }" +
        "}";

    @Override
    public String name() { return "Windows SAPI fallback"; }

    public static boolean isWindows() {
        String os = System.getProperty("os.name", "");
        return os.toLowerCase().startsWith("windows");
    }
    @Override
    public boolean init() {
        if (!isWindows())
            return false;
        try {
            ProcessBuilder pb = new ProcessBuilder("powershell.exe", "-NoLogo", "-NoProfile",
                    "-NonInteractive", "-ExecutionPolicy", "Bypass", "-WindowStyle", "Hidden",
                    "-Command", SCRIPT);
            pb.redirectErrorStream(true);
            pb.redirectOutput(ProcessBuilder.Redirect.to(new java.io.File("NUL")));
            process = pb.start();
            writer = new BufferedWriter(new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8));
            return process.isAlive();
        }
        catch (Throwable t) {
            process = null;
            writer = null;
            return false;
        }
    }
    private boolean send(String line) {
        if ((writer == null) || (process == null) || !process.isAlive())
            return false;
        try {
            writer.write(line.replace('\r', ' ').replace('\n', ' '));
            writer.newLine();
            writer.flush();
            return true;
        }
        catch (Throwable t) {
            return false;
        }
    }
    @Override
    public boolean say(String text, boolean interrupt) {
        return send(interrupt ? "__I__" + text : text);
    }
    @Override
    public boolean stop() { return send("__STOP__"); }
    @Override
    public void shutdown() {
        try {
            if (writer != null)
                writer.close();
        }
        catch (Throwable t) { }
        if (process != null)
            process.destroy();
    }
}
