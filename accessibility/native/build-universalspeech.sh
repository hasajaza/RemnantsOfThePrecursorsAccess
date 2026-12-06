#!/usr/bin/env bash
# Builds a 64-bit UniversalSpeech.dll with its Java (JNI) functions using MinGW-w64.
# Needs: git, x86_64-w64-mingw32-gcc (Debian/Ubuntu package gcc-mingw-w64-x86-64).
# Usage: accessibility/native/build-universalspeech.sh [output-dir]
set -euo pipefail

COMMIT=25e8b49c2f9df67f8baa0fbcb25fb1a0f1a3a558
OUT="$(cd "${1:-.}" && pwd)"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

git clone --quiet https://github.com/qtnc/UniversalSpeech.git "$WORK/UniversalSpeech"
cd "$WORK/UniversalSpeech"
git checkout --quiet "$COMMIT"

# Fix for composePath() in src/windows/misc.c, which builds the path of the
# screen reader client DLLs (nvdaControllerClient.dll, sa_api.dll, dolapi.dll,
# zdsrapi.dll) next to UniversalSpeech.dll. It passes (path-c)-3 as the buffer
# size, a negative number. The Microsoft compiler's swprintf takes it as a huge
# size and works; with MinGW the call goes to msvcrt's _snwprintf, which writes
# nothing for a negative size. The path then stays ...\UniversalSpeech.dll and
# NVDA is never found. The fix passes the space left in the 300-character
# buffer. UNPATCHED=1 builds the original code (used by the tests as a control).
if [ "${UNPATCHED:-0}" != 1 ]; then
    OLD='swprintf(c+1, (path-c)-3, L"%s", dll);'
    NEW='swprintf(c+1, 300-(c+1-path), L"%s", dll);'
    grep -qF "$OLD" src/windows/misc.c || { echo "composePath line not found in misc.c"; exit 1; }
    sed -i "s|swprintf(c+1, (path-c)-3, L\"%s\", dll);|$NEW|" src/windows/misc.c
    grep -qF "$NEW" src/windows/misc.c || { echo "composePath fix not applied"; exit 1; }
    echo "Applied the composePath fix"
fi

x86_64-w64-mingw32-gcc -std=gnu99 -DRELEASE -mthreads -s -O2 -shared -static-libgcc \
    -o "$OUT/UniversalSpeech.dll" \
    src/windows/*.c src/*.c src/java/*.c src/windows/main.def \
    -Wl,--add-stdcall-alias -Wl,--enable-stdcall-fixup \
    -lole32 -loleaut32 -luuid -lpsapi -lversion 2>&1 | grep -iv "warning" || true

test -f "$OUT/UniversalSpeech.dll"
# the Java binding needs these exports
x86_64-w64-mingw32-objdump -p "$OUT/UniversalSpeech.dll" | grep -c "Java_quentinc_UniversalSpeech_" \
    | { read n; echo "JNI exports: $n"; [ "$n" -ge 7 ]; }
echo "Built $OUT/UniversalSpeech.dll"
