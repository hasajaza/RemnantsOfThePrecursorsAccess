# Native speech libraries (Windows 64-bit)

The accessibility mod speaks through screen readers with
[Universal Speech](https://github.com/qtnc/UniversalSpeech) by Quentin Cosendey.
The Java side is the official class `quentinc.UniversalSpeech` (in `src/quentinc`,
unchanged from the Universal Speech repository). These are the native files it needs.
They go next to `Remnants.jar`, and the launcher puts that folder on `java.library.path`.

| File | What it is | Source | License |
|---|---|---|---|
| `win64/UniversalSpeech.dll` | Universal Speech with its JNI functions (`Java_quentinc_UniversalSpeech_*`), x86-64 | Built from qtnc/UniversalSpeech, commit `25e8b49c2f9df67f8baa0fbcb25fb1a0f1a3a558` (4 April 2025), with `build-universalspeech.sh` | MIT, see `../licenses/UniversalSpeech-MIT.txt` |
| `win64/nvdaControllerClient.dll` | NVDA Controller Client, 64-bit. Universal Speech loads it under this name from its own folder to talk to NVDA | `nvdaControllerClient64.dll` from the PyPI package accessible_output2 0.17, renamed. It comes from NV Access (github.com/nvaccess/nvda, extras/controllerClient) | LGPL 2.1, see `../licenses/LGPL-2.1.txt` |

SHA-256:

```
8b4afa6de035204753220050af8e8123d6a85aaec55278fc37b7124c6fd9d05e  win64/UniversalSpeech.dll
41c1f5df5997e798fcfbf7c8f2589de811e768b069a60710600cf57cb23a0b09  win64/nvdaControllerClient.dll
```

JAWS needs no extra file: Universal Speech drives it through the JAWS COM API (`FreedomSci.JawsApi`),
which JAWS registers when it is installed.

Universal Speech's own build files target 32-bit Windows and MSVC, so the 64-bit DLL is built with
MinGW-w64 instead. The command is in `build-universalspeech.sh`, which the GitHub Actions workflow runs
on every build to check that the source still builds with the same exports.
