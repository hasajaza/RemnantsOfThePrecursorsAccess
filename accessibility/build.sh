#!/usr/bin/env bash
# Remnants of the Precursors Accessibility Mod - build script.
#
# Builds Remnants.jar (the game with the accessibility layer) from src/,
# compiles the tests and runs the unit tests.
#
# Needs a JDK 11 or newer (javac, jar). The classes target Java 8, like the
# original game, so the jar runs on any Java 8+ runtime.
#
# Usage: accessibility/build.sh [--no-tests]
# Output: accessibility/out/Remnants.jar, accessibility/out/test-classes,
#         accessibility/out/unit-test-report.txt
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="${OUT:-$ROOT/accessibility/out}"
RUN_TESTS=1
[ "${1:-}" = "--no-tests" ] && RUN_TESTS=0

echo "== Compiling the game and the accessibility layer"
rm -rf "$OUT/classes" "$OUT/test-classes"
mkdir -p "$OUT/classes" "$OUT/test-classes"
(cd "$ROOT" && find src -name '*.java' > "$OUT/sources.txt")
(cd "$ROOT" && javac --release 8 -encoding UTF-8 -nowarn -d "$OUT/classes" @"$OUT/sources.txt")

echo "== Copying game resources"
# images, sounds, fonts, language files... everything in src that is not source code
(cd "$ROOT/src" && find . -type f ! -name '*.java' ! -name '.gitignore' -print0 \
    | tar --null -cf - --files-from=-) | (cd "$OUT/classes" && tar -xf -)

echo "== Writing Remnants.jar"
cat > "$OUT/manifest.txt" <<EOF
Main-Class: rotp.Rotp
Implementation-Title: Remnants of the Precursors Accessibility Mod
EOF
rm -f "$OUT/Remnants.jar"
jar --create --file "$OUT/Remnants.jar" --manifest "$OUT/manifest.txt" -C "$OUT/classes" .
ls -l "$OUT/Remnants.jar"

echo "== Compiling tests"
javac --release 8 -encoding UTF-8 -nowarn -cp "$OUT/classes" -d "$OUT/test-classes" \
    "$ROOT"/accessibility/tests/rotp/ui/access/*.java

if [ "$RUN_TESTS" = 1 ]; then
    echo "== Running unit tests"
    # On Windows the real UniversalSpeech.dll is loaded from accessibility/native/win64.
    # Git Bash on Windows: give Java Windows paths and the ; separator
    wp() { if command -v cygpath >/dev/null; then cygpath -w "$1"; else echo "$1"; fi; }
    SEP=":"; case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) SEP=";";; esac
    java -Djava.awt.headless=true "-Djava.library.path=$(wp "$ROOT/accessibility/native/win64")" \
        -cp "$(wp "$OUT/test-classes")$SEP$(wp "$OUT/classes")" rotp.ui.access.UnitTests "$(wp "$OUT/unit-test-report.txt")"
fi
echo "== Done"
