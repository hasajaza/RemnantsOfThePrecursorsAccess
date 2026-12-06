#!/usr/bin/env bash
# Remnants of the Precursors Accessibility Mod - assemble the Windows 64-bit package.
#
# Run accessibility/build.sh first. Then give a 64-bit Windows Java runtime
# (Java 11 or newer, with the java.desktop, jdk.accessibility and jdk.management
# modules), either
#   JRE_DIR=<folder containing bin/javaw.exe>
# or
#   JDK4PY_WHEEL=<jdk4py-...-win_amd64.whl>   (its jdk4py/java-runtime folder is used)
#
# Optional: TEST_REPORT=<file> is copied into the package as TEST-REPORT.txt.
# Output: accessibility/out/RemnantsAccessible-<version>-win64.zip
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="${OUT:-$ROOT/accessibility/out}"
VERSION="${VERSION:-1.0.3}"
NAME="RemnantsAccessible-$VERSION-win64"
DIST="$OUT/$NAME"

[ -f "$OUT/Remnants.jar" ] || { echo "Run accessibility/build.sh first"; exit 1; }

# zip with the zip tool where present, otherwise with the JDK's jar tool
zipdir() { # zipdir <archive> <folder-to-add> (run in the folder's parent)
    if command -v zip >/dev/null; then zip -q -r -9 "$1" "$2"; else jar --create --no-manifest --file "$1" "$2"; fi
}
SEP=":"; case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) SEP=";";; esac
wp() { if command -v cygpath >/dev/null; then cygpath -w "$1"; else echo "$1"; fi; }

echo "== Preparing $DIST"
rm -rf "$DIST" "$OUT/$NAME.zip"
mkdir -p "$DIST/licenses" "$DIST/source"

echo "== Java runtime"
if [ -n "${JRE_DIR:-}" ]; then
    cp -r "$JRE_DIR" "$DIST/jre"
elif [ -n "${JDK4PY_WHEEL:-}" ]; then
    TMP="$(mktemp -d)"
    unzip -q "$JDK4PY_WHEEL" 'jdk4py/java-runtime/*' -d "$TMP"
    mv "$TMP/jdk4py/java-runtime" "$DIST/jre"
    rm -rf "$TMP"
else
    echo "Set JRE_DIR or JDK4PY_WHEEL"; exit 1
fi
[ -f "$DIST/jre/bin/javaw.exe" ] || { echo "Not a Windows Java runtime: $DIST/jre/bin/javaw.exe missing"; exit 1; }
grep -q 'java.desktop' "$DIST/jre/release" || { echo "The Java runtime lacks java.desktop"; exit 1; }
# jdk.accessibility holds the Java Access Bridge. Without it Java stops at startup
# on computers where the bridge is turned on (JAWS does this).
grep -q 'jdk.accessibility' "$DIST/jre/release" || { echo "The Java runtime lacks jdk.accessibility"; exit 1; }
grep -q 'jdk.management' "$DIST/jre/release" || { echo "The Java runtime lacks jdk.management"; exit 1; }
grep '^JAVA_VERSION' "$DIST/jre/release"

echo "== Game, speech libraries, scripts and documents"
cp "$OUT/Remnants.jar" "$DIST/"
cp "$ROOT/accessibility/native/win64/UniversalSpeech.dll" "$DIST/"
cp "$ROOT/accessibility/native/win64/nvdaControllerClient.dll" "$DIST/"
cp "$ROOT/launch4j/rotp.ico" "$DIST/"
cp "$ROOT/LICENSE" "$DIST/LICENSE.txt"
cp "$ROOT"/accessibility/licenses/*.txt "$DIST/licenses/"
for f in "$ROOT"/accessibility/windows/*; do
    cp "$f" "$DIST/"
done
if [ -n "${TEST_REPORT:-}" ]; then
    cp "$TEST_REPORT" "$DIST/TEST-REPORT.txt"
fi
java -cp "$(wp "$OUT/test-classes")$SEP$(wp "$OUT/classes")" rotp.ui.access.WriteDefaultSettings "$(wp "$DIST")"

echo "== Source code"
SRCTMP="$(mktemp -d)"
(cd "$ROOT" && find src accessibility LICENSE README.md -type f ! -path 'accessibility/out/*' \
    ! -name '*.png' ! -name '*.jpg' ! -name '*.wav' ! -name '*.ttf' ! -name '*.otf' ! -name '*.pdf' ! -name '*.dll' -print0 \
    | tar --null -cf - --files-from=-) | (mkdir -p "$SRCTMP/RemnantsAccessible-source" && cd "$SRCTMP/RemnantsAccessible-source" && tar -xf -)
(cd "$SRCTMP" && zipdir "$DIST/source/RemnantsAccessible-source.zip" RemnantsAccessible-source)
rm -rf "$SRCTMP"
echo "The game's images, sounds and fonts are inside Remnants.jar; the source zip holds the code, text and build files." \
    > "$DIST/source/README.txt"

echo "== Windows line endings for scripts and text files"
for f in "$DIST"/*.bat "$DIST"/*.txt "$DIST"/accessibility.ini "$DIST"/licenses/*.txt "$DIST"/source/README.txt; do
    sed -i 's/\r$//; s/$/\r/' "$f"
done

echo "== Zip"
if [ "${NO_ZIP:-0}" = 1 ]; then echo "NO_ZIP=1: folder left unzipped"; exit 0; fi
(cd "$OUT" && zipdir "$NAME.zip" "$NAME")
ls -l "$OUT/$NAME.zip"
(cd "$OUT" && (sha256sum "$NAME.zip" 2>/dev/null || certutil -hashfile "$NAME.zip" SHA256) | tee "$NAME.zip.sha256")
