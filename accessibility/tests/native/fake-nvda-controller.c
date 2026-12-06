/*
 * Remnants of the Precursors Accessibility Mod - test helper, not shipped.
 *
 * A stand-in for nvdaControllerClient.dll with the same four functions.
 * It reports NVDA as running and appends every text it is asked to speak
 * to the file named by the environment variable FAKE_NVDA_LOG (UTF-8, one
 * line per call). Used on the Windows build machine, which has no NVDA, to
 * check that Universal Speech finds and loads the controller client from
 * its own folder and sends speech through it.
 */
#include <windows.h>
#include <stdio.h>

static void logLine(const char* prefix, const wchar_t* text) {
    char path[MAX_PATH];
    DWORD n = GetEnvironmentVariableA("FAKE_NVDA_LOG", path, MAX_PATH);
    if (n == 0 || n >= MAX_PATH)
        return;
    FILE* f = fopen(path, "ab");
    if (!f)
        return;
    fputs(prefix, f);
    if (text) {
        int len = WideCharToMultiByte(CP_UTF8, 0, text, -1, NULL, 0, NULL, NULL);
        if (len > 0) {
            char* buf = (char*) HeapAlloc(GetProcessHeap(), 0, len);
            if (buf) {
                WideCharToMultiByte(CP_UTF8, 0, text, -1, buf, len, NULL, NULL);
                fputs(buf, f);
                HeapFree(GetProcessHeap(), 0, buf);
            }
        }
    }
    fputs("\n", f);
    fclose(f);
}
__declspec(dllexport) unsigned long __stdcall nvdaController_testIfRunning(void) { return 0; }
__declspec(dllexport) unsigned long __stdcall nvdaController_speakText(const wchar_t* text) { logLine("speak: ", text); return 0; }
__declspec(dllexport) unsigned long __stdcall nvdaController_cancelSpeech(void) { logLine("cancel", NULL); return 0; }
__declspec(dllexport) unsigned long __stdcall nvdaController_brailleMessage(const wchar_t* text) { logLine("braille: ", text); return 0; }
