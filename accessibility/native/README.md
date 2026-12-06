# Native speech libraries (Windows 64-bit)

The accessibility mod speaks through screen readers with
[Universal Speech](https://github.com/qtnc/UniversalSpeech) by Quentin Cosendey.
The Java side is the official class `quentinc.UniversalSpeech` (in `src/quentinc`,
unchanged from the Universal Speech repository). These are the native files it needs.
They go next to `Remnants.jar`, and the launcher puts that folder on `java.library.path`.

| File | What it is | Source | License |
|---|---|---|---|
| `win64/UniversalSpeech.dll` | Universal Speech with its JNI functions (`Java_quentinc_UniversalSpeech_*`), x86-64 | Built from qtnc/UniversalSpeech, commit `25e8b49c2f9df67f8baa0fbcb25fb1a0f1a3a558` (4 April 2025), with `build-universalspeech.sh`, which applies one fix (below) | MIT, see `../licenses/UniversalSpeech-MIT.txt` |
| `win64/nvdaControllerClient.dll` | NVDA Controller Client, 64-bit. Universal Speech loads it under this name from its own folder to talk to NVDA | `nvdaControllerClient64.dll` from the PyPI package accessible_output2 0.17, renamed. It comes from NV Access (github.com/nvaccess/nvda, extras/controllerClient) | LGPL 2.1, see `../licenses/LGPL-2.1.txt` |

SHA-256:

```
4ddcccc12fa4de9ed322c99eaf467b03ace05177c412b6fb9cd4d05fb84e0a46  win64/UniversalSpeech.dll
41c1f5df5997e798fcfbf7c8f2589de811e768b069a60710600cf57cb23a0b09  win64/nvdaControllerClient.dll
```

JAWS needs no extra file: Universal Speech drives it through the JAWS COM API (`FreedomSci.JawsApi`),
which JAWS registers when it is installed.

Universal Speech's own build files target 32-bit Windows and MSVC, so the 64-bit DLL is built with
MinGW-w64 instead. The command is in `build-universalspeech.sh`, which the GitHub Actions workflow runs
on every build to check that the source still builds with the same exports.

## Fix applied to Universal Speech

`composePath()` in `src/windows/misc.c` builds the full path of the screen reader client DLLs
(`nvdaControllerClient.dll`, and also `sa_api.dll`, `dolapi.dll`, `zdsrapi.dll`) in the folder of
`UniversalSpeech.dll`. It passes `(path-c)-3` as the buffer size to `swprintf`, which is a negative number.
The Microsoft compiler treats it as a very large size and the call works. Built with MinGW, the call goes
to msvcrt's `_snwprintf`, which writes nothing for a negative size, so the path stays
`...\UniversalSpeech.dll` and the NVDA controller client is never loaded: NVDA is not detected and speech
falls back to SAPI. Versions 1.0 to 1.0.3 of the mod had this bug. `build-universalspeech.sh` replaces the
size with the space left in the buffer, `300-(c+1-path)`; nothing else in Universal Speech is changed.
`UNPATCHED=1` builds the original code, which the tests use as a control.

The Windows build runs `NvdaLoadTest` (in `../tests`) with a stand-in controller client
(`../tests/native/fake-nvda-controller.c`, test only, not shipped) that reports NVDA as running and records
what it is asked to say. The test checks that Universal Speech finds NVDA and speaks through it, with the
package's DLL and, as a control, with the unpatched build. It does not replace a test with the real NVDA.
