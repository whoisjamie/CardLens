#!/usr/bin/env bash
set -euo pipefail

# Run after assembleRelease. A debug build cannot detect this R8 regression.
project_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
apk="${1:-$project_dir/app/build/outputs/apk/release/app-release.apk}"
sdk_dir="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
analyzer="${APKANALYZER:-$sdk_dir/cmdline-tools/latest/bin/apkanalyzer}"

if [[ ! -f "$apk" || ! -x "$analyzer" ]]; then
    echo "Build the release APK first and set ANDROID_HOME or APKANALYZER to the Android SDK tools." >&2
    exit 1
fi

if [[ "$("$analyzer" manifest debuggable "$apk")" != "false" ]]; then
    echo "Expected a non-debuggable release APK." >&2
    exit 1
fi

# These classes are named by ML Kit's merged-manifest metadata. Firebase's
# component discovery calls their public no-argument constructors reflectively.
for registrar in \
    com.google.mlkit.common.internal.CommonComponentRegistrar \
    com.google.mlkit.vision.common.internal.VisionCommonRegistrar \
    com.google.mlkit.vision.text.internal.TextRegistrar; do
    if ! "$analyzer" dex code --class "$registrar" --method '<init>()V' "$apk" > /dev/null; then
        echo "Missing ML Kit reflection entry point: $registrar.<init>()" >&2
        exit 1
    fi
done

echo "PASS: release APK retains all three ML Kit registrar constructors."
