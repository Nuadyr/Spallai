#!/usr/bin/env bash
# Build Spallai.apk locally (Linux/macOS). Mirrors .github/workflows/build.yml.
# Needs: Gradle 9.8.2, Android SDK (ANDROID_HOME), JDK 21+. Run: scripts/build-apk.sh [--skip-tests]
# Signing: set SPALLAI_KEYSTORE + SPALLAI_KEYSTORE_PASSWORD (+ optional SPALLAI_KEY_ALIAS), otherwise a key is
# created once at ~/.spallai/release.jks and reused so later builds install over earlier ones.
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.." || exit 1

die() {
  printf 'error: %s\n' "$*" >&2
  exit 1
}

command -v gradle >/dev/null || die "gradle not found. Install Gradle 9.8.2."
command -v keytool >/dev/null || die "keytool not found. Install a JDK (21+)."

if [[ "${1:-}" != "--skip-tests" ]]; then
  gradle --warning-mode=fail :app:assembleDebugAndroidTest
fi

if [[ -n "${SPALLAI_KEYSTORE:-}" ]]; then
  KS="$SPALLAI_KEYSTORE"
  export KS_PASS="${SPALLAI_KEYSTORE_PASSWORD:?set SPALLAI_KEYSTORE_PASSWORD}"
  ALIAS="${SPALLAI_KEY_ALIAS:-release}"
else
  KS="$HOME/.spallai/release.jks"
  export KS_PASS="spallai-local"
  ALIAS="release"

  if [[ ! -f "$KS" ]]; then
    mkdir -p "$(dirname "$KS")"
    keytool -genkeypair \
      -keystore "$KS" \
      -alias "$ALIAS" \
      -keyalg RSA \
      -keysize 2048 \
      -validity 10000 \
      -storepass "$KS_PASS" \
      -keypass "$KS_PASS" \
      -dname "CN=Spallai, O=Nuadyr"
  fi
fi

export KS_FILE="$KS" KS_ALIAS="$ALIAS"
rm -rf dist
gradle --warning-mode=fail :app:assembleRelease

mkdir -p dist
cp app/build/outputs/apk/release/app-release.apk dist/Spallai.apk
printf 'Done: dist/Spallai.apk (install with: adb install -r dist/Spallai.apk)\n'
