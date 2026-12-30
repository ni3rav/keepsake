#!/usr/bin/env bash
# Build Keepsake inside the rootless Podman container. Nothing is installed on the host.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
IMAGE="${KEEPSAKE_IMAGE:-localhost/keepsake-builder:latest}"
CACHE_VOLUME="${KEEPSAKE_GRADLE_VOLUME:-keepsake-gradle-cache}"

usage() {
    cat <<'EOF'
Usage: ./build.sh <command>

Commands:
  debug     Build the debug APK into ./dist/keepsake-debug.apk
  release   Build the release APK into ./dist/ (signed when KEEPSAKE_KEYSTORE_* env vars are set)
  test      Run the unit tests
  lint      Run Android lint on the debug variant
EOF
}

if [[ $# -ne 1 ]]; then
    usage >&2
    exit 2
fi

COMMAND="$1"
case "$COMMAND" in
    debug|release|test|lint) ;;
    -h|--help|help)
        usage
        exit 0
        ;;
    *)
        usage >&2
        exit 2
        ;;
esac

if ! command -v podman >/dev/null 2>&1; then
    echo "podman is required: sudo dnf install -y podman" >&2
    exit 1
fi

if ! podman image exists "$IMAGE" 2>/dev/null; then
    echo "Building container image $IMAGE ..."
    podman build -t "$IMAGE" -f "$ROOT/Containerfile" "$ROOT"
fi

mkdir -p "$ROOT/dist"

EXTRA_ARGS=()
if [[ "$COMMAND" == "release" && -n "${KEEPSAKE_KEYSTORE_PATH:-}" ]]; then
    if [[ ! -f "$KEEPSAKE_KEYSTORE_PATH" ]]; then
        echo "Keystore not found: $KEEPSAKE_KEYSTORE_PATH" >&2
        exit 1
    fi
    if [[ -z "${KEEPSAKE_KEYSTORE_PASSWORD:-}" || -z "${KEEPSAKE_KEY_ALIAS:-}" || -z "${KEEPSAKE_KEY_PASSWORD:-}" ]]; then
        echo "Missing one of KEEPSAKE_KEYSTORE_PASSWORD, KEEPSAKE_KEY_ALIAS, KEEPSAKE_KEY_PASSWORD" >&2
        exit 1
    fi
    EXTRA_ARGS+=(
        -v "$KEEPSAKE_KEYSTORE_PATH:/run/secrets/keepsake.jks:ro"
        -e "KEEPSAKE_KEYSTORE_PATH=/run/secrets/keepsake.jks"
        -e "KEEPSAKE_KEYSTORE_PASSWORD=${KEEPSAKE_KEYSTORE_PASSWORD}"
        -e "KEEPSAKE_KEY_ALIAS=${KEEPSAKE_KEY_ALIAS}"
        -e "KEEPSAKE_KEY_PASSWORD=${KEEPSAKE_KEY_PASSWORD}"
    )
fi

run_in_container() {
    podman run --rm \
        --userns=keep-id \
        --user "$(id -u):$(id -g)" \
        -v "$ROOT:/workspace" \
        -v "$CACHE_VOLUME:/gradle-cache" \
        -w /workspace \
        -e HOME=/tmp \
        -e GRADLE_USER_HOME=/gradle-cache \
        -e ANDROID_USER_HOME=/gradle-cache/.android \
        -e GRADLE_OPTS="-Dorg.gradle.daemon=false" \
        "${EXTRA_ARGS[@]}" \
        "$IMAGE" \
        "$@"
}

case "$COMMAND" in
    debug)
        run_in_container gradle --no-daemon assembleDebug
        cp "$ROOT/app/build/outputs/apk/debug/app-debug.apk" "$ROOT/dist/keepsake-debug.apk"
        echo "APK: $ROOT/dist/keepsake-debug.apk"
        ;;
    release)
        rm -f "$ROOT/app/build/outputs/apk/release/"*.apk
        run_in_container gradle --no-daemon assembleRelease
        if [[ -f "$ROOT/app/build/outputs/apk/release/app-release.apk" ]]; then
            APK="$ROOT/app/build/outputs/apk/release/app-release.apk"
        else
            APK="$(find "$ROOT/app/build/outputs/apk/release" -maxdepth 1 -name '*.apk' | head -n 1)"
        fi
        if [[ -z "$APK" ]]; then
            echo "No release APK produced" >&2
            exit 1
        fi
        cp "$APK" "$ROOT/dist/keepsake-release.apk"
        cp "$APK" "$ROOT/dist/keepsake.apk"
        if command -v sha256sum >/dev/null 2>&1; then
            (cd "$ROOT/dist" && sha256sum keepsake.apk > keepsake.apk.sha256)
            echo "SHA-256: $ROOT/dist/keepsake.apk.sha256"
        fi
        if [[ "$(basename "$APK")" == *"unsigned"* ]]; then
            echo "WARNING: Built UNSIGNED release APK ($(basename "$APK")). Set KEEPSAKE_KEYSTORE_* env vars to sign." >&2
        else
            echo "Signed APK verified output: $(basename "$APK")"
        fi
        echo "APK: $ROOT/dist/keepsake-release.apk"
        ;;
    test)
        run_in_container gradle --no-daemon testDebugUnitTest
        ;;
    lint)
        run_in_container gradle --no-daemon lintDebug
        ;;
esac
