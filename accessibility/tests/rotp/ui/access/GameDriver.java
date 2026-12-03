/*
 * Remnants of the Precursors Accessibility Mod
 * Licensed under the GNU General Public License, Version 3.
 */
package rotp.ui.access;

import java.awt.Robot;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import rotp.ui.access.speech.SpeechManager;

/**
 * Drives the real game with simulated key presses (java.awt.Robot) and
 * records every announcement made by the accessibility layer. Used by the
 * integration test, which runs under a virtual X display.
 */
public class GameDriver {
    public final List<String> spoken = new ArrayList<>();
    private int mark = 0;
    private final Robot robot;

    public GameDriver() throws Exception {
        robot = new Robot();
        robot.setAutoDelay(40);
        SpeechManager.instance().addListener(s -> {
            synchronized (spoken) {
                spoken.add(s);
            }
            System.out.println("SPEECH: " + s);
        });
    }
    public void mark() { synchronized (spoken) { mark = spoken.size(); } }
    public List<String> sinceMark() {
        synchronized (spoken) { return new ArrayList<>(spoken.subList(mark, spoken.size())); }
    }
    /** Wait until an announcement containing text appears after the mark. */
    public boolean waitFor(String text, long ms) {
        long end = System.currentTimeMillis() + ms;
        while (System.currentTimeMillis() < end) {
            for (String s : sinceMark())
                if (s.toLowerCase().contains(text.toLowerCase()))
                    return true;
            sleep(100);
        }
        return false;
    }
    public void key(int code) { key(code, false, false); }
    public void key(int code, boolean ctrl, boolean shift) {
        if (ctrl) robot.keyPress(KeyEvent.VK_CONTROL);
        if (shift) robot.keyPress(KeyEvent.VK_SHIFT);
        robot.keyPress(code);
        robot.keyRelease(code);
        if (shift) robot.keyRelease(KeyEvent.VK_SHIFT);
        if (ctrl) robot.keyRelease(KeyEvent.VK_CONTROL);
        sleep(250);
    }
    /** Mark, press a key, and wait briefly for the response. */
    public List<String> press(int code) { return press(code, false, false); }
    public List<String> press(int code, boolean ctrl, boolean shift) {
        mark();
        key(code, ctrl, shift);
        sleep(300);
        return sinceMark();
    }
    public void type(String s) {
        for (char c : s.toCharArray()) {
            int code = KeyEvent.getExtendedKeyCodeForChar(c);
            boolean upper = Character.isUpperCase(c);
            key(code, false, upper);
        }
    }
    public static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { }
    }
}
