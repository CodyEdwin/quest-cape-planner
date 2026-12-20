#!/usr/bin/env bash
# Build wrapper mirroring the runelite-mobile build stack:
#   JDK 17 + Android SDK (compileSdk 34, build-tools 35.0.1) + Gradle 8.13 wrapper.
# Low-memory defaults (--no-daemon --max-workers=1) keep dexing alive on RAM-constrained devices.
# Usage: ./build.sh [gradle arguments]   (default: :app:assembleDebug)
set -euo pipefail
cd "$(dirname "$0")"

# Find a JDK 17: honour JAVA_HOME, then a java 17 on PATH, then the local toolchain.
if [ -z "${JAVA_HOME:-}" ] || ! "$JAVA_HOME/bin/java" -version 2>&1 | grep -q '"17\.'; then
    if command -v java >/dev/null 2>&1 && java -version 2>&1 | grep -q '"17\.'; then
        JAVA_BIN="$(readlink -f "$(command -v java)")"
        export JAVA_HOME="$(dirname "$(dirname "$JAVA_BIN")")"
    elif [ -x "${HOME}/tools/jdk-17.0.21+9/bin/java" ]; then
        export JAVA_HOME="${HOME}/tools/jdk-17.0.21+9"
    fi
fi

GRADLE_ARGS=()
if [ "$#" -eq 0 ]; then
    set -- :app:assembleDebug
fi

# aarch64/arm64 hosts need the SDK's native aapt2 instead of AGP's x86_64 one.
case "$(uname -m)" in
    aarch64|arm64)
        SDK_DIR=""
        if [ -f local.properties ]; then
            SDK_DIR="$(grep -E '^sdk\.dir=' local.properties | head -1 | cut -d= -f2- || true)"
        fi
        if [ -z "$SDK_DIR" ]; then
            SDK_DIR="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
        fi
        SDK_AAPT2="$SDK_DIR/build-tools/35.0.1/aapt2"
        if [ -n "$SDK_DIR" ] && [ -x "$SDK_AAPT2" ]; then
            GRADLE_ARGS+=("-Pandroid.aapt2FromMavenOverride=$SDK_AAPT2")
        fi
        ;;
esac

exec ./gradlew "$@" --no-daemon --max-workers=1 --console=plain "${GRADLE_ARGS[@]}"
