#!/usr/bin/env bash
# Builds questcapeplanner.jar for RuneLite 1.13.9 (desktop + runelite-mobile custom plugins).
# Compiles the shared pure-Java planner core (../core) together with the plugin sources
# against the official RuneLite runtime jar, and bundles them with the JetBrainsMono Nerd Fonts.
set -euo pipefail
cd "$(dirname "$0")"

find_jdk() {
    if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
        echo "$JAVA_HOME"
        return 0
    fi
    for candidate in "$HOME/tools/jdk-17.0.21+9" "/home/reich/tools/jdk-17.0.21+9"; do
        if [ -x "$candidate/bin/javac" ]; then
            echo "$candidate"
            return 0
        fi
    done
    if command -v javac >/dev/null 2>&1; then
        dirname "$(dirname "$(readlink -f "$(command -v javac)")")"
        return 0
    fi
    echo "No JDK 17 found; set JAVA_HOME" >&2
    return 1
}

JDK="$(find_jdk)"
JAVAC="$JDK/bin/javac"
JAR="$JDK/bin/jar"

# Official RuneLite 1.13.9 runtime jar (merged release jar bundled with runelite-mobile,
# or the individual 1.13.9 jars that are on the plugin classpath together with their deps).
RL_JAR="${RUNELITE_JAR:-}"
if [ -z "$RL_JAR" ]; then
    for candidate in \
        "$HOME/runelite-mobile/runelite/src/main/assets/components/runelite/runelite.jar" \
        "/home/reich/runelite-mobile/runelite/src/main/assets/components/runelite/runelite.jar"; do
        if [ -f "$candidate" ]; then
            RL_JAR="$candidate"
            break
        fi
    done
fi
if [ -z "$RL_JAR" ] || [ ! -f "$RL_JAR" ]; then
    echo "RuneLite 1.13.9 runtime jar not found. Set RUNELITE_JAR (e.g. runelite-mobile/runelite/src/main/assets/components/runelite/runelite.jar)." >&2
    exit 1
fi
if [ "$(unzip -l "$RL_JAR" 2>/dev/null | grep -c 'com/google/gson/Gson.class')" -eq 0 ]; then
    echo "RUNELITE_JAR must include RuneLite's bundled dependencies (Gson, Guice, slf4j); pass the merged runelite.jar." >&2
    exit 1
fi

ROOT="$(cd .. && pwd)"
CORE_SRC="$ROOT/core/src/main/java"
PLUGIN_SRC="$(pwd)/src/main/java"
PLUGIN_RES="$(pwd)/src/main/resources"
OUT="$(pwd)/build"

rm -rf "$OUT/classes"
mkdir -p "$OUT/classes"
find "$CORE_SRC" "$PLUGIN_SRC" -name '*.java' | sort > "$OUT/sources.txt"
echo "Compiling $(wc -l < "$OUT/sources.txt") Java files with JDK at $JDK"
"$JAVAC" --release 17 -encoding UTF-8 -Xlint:deprecation -Xlint:unchecked \
    -cp "$RL_JAR" -d "$OUT/classes" @"$OUT/sources.txt"
cp -R "$PLUGIN_RES/." "$OUT/classes/"
"$JAR" --create --file "$OUT/questcapeplanner.jar" -C "$OUT/classes" .
echo "Built $OUT/questcapeplanner.jar ($(du -h "$OUT/questcapeplanner.jar" | cut -f1))"
