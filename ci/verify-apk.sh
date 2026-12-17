#!/usr/bin/env bash
# Verify one built release APK before it can be published:
# its badging must carry the expected versionName and versionCode,
# its native libraries must be exactly the expected ABI set, and
# its signing certificate SHA-256 must match the pin in
# ci/build-config.env. Any mismatch fails the workflow run.
#
# Usage: ci/verify-apk.sh <apk> <versionName> <versionCode> <abis> <cert-sha256>
#   <abis> is a comma separated list, for example arm64-v8a for a
#   split APK or arm64-v8a,x86_64 for the universal APK.
# AAPT2 and APKSIGNER can be set to override tool lookup; otherwise
# the newest build-tools under ANDROID_HOME are used.
set -euo pipefail

APK="$1"
EXPECTED_VERSION_NAME="$2"
EXPECTED_VERSION_CODE="$3"
EXPECTED_ABIS="$4"
EXPECTED_CERT_SHA256="$5"

if [ ! -f "$APK" ]; then
  echo "::error::APK not found: $APK"
  exit 1
fi

find_tool() {
  local name="$1"
  local override="$2"
  if [ -n "$override" ]; then
    echo "$override"
    return
  fi
  local found=""
  local candidate
  for candidate in "${ANDROID_HOME:-}"/build-tools/*/"$name"; do
    [ -x "$candidate" ] && found="$candidate"
  done
  if [ -z "$found" ]; then
    echo "::error::Could not find $name under ANDROID_HOME/build-tools. Set ANDROID_HOME or the ${name^^} variable." >&2
    exit 1
  fi
  echo "$found"
}

AAPT2_BIN="$(find_tool aapt2 "${AAPT2:-}")"
APKSIGNER_BIN="$(find_tool apksigner "${APKSIGNER:-}")"

BADGING="$("$AAPT2_BIN" dump badging "$APK")"
PACKAGE_LINE="$(printf '%s\n' "$BADGING" | grep -m1 '^package: ' || true)"
ACTUAL_VERSION_CODE="$(printf '%s' "$PACKAGE_LINE" | sed -n "s/.*versionCode='\([^']*\)'.*/\1/p")"
ACTUAL_VERSION_NAME="$(printf '%s' "$PACKAGE_LINE" | sed -n "s/.*versionName='\([^']*\)'.*/\1/p")"

if [ "$ACTUAL_VERSION_NAME" != "$EXPECTED_VERSION_NAME" ]; then
  echo "::error::$APK versionName is '$ACTUAL_VERSION_NAME', expected '$EXPECTED_VERSION_NAME'."
  exit 1
fi
if [ "$ACTUAL_VERSION_CODE" != "$EXPECTED_VERSION_CODE" ]; then
  echo "::error::$APK versionCode is '$ACTUAL_VERSION_CODE', expected '$EXPECTED_VERSION_CODE'."
  exit 1
fi

NATIVE_LINE="$(printf '%s\n' "$BADGING" | grep -m1 '^native-code: ' || true)"
ACTUAL_ABIS="$(printf '%s' "$NATIVE_LINE" | grep -o "'[^']*'" | tr -d "'" | sort | paste -sd, -)"
EXPECTED_ABIS_SORTED="$(printf '%s' "$EXPECTED_ABIS" | tr ',' '\n' | sort | paste -sd, -)"
if [ "$ACTUAL_ABIS" != "$EXPECTED_ABIS_SORTED" ]; then
  echo "::error::$APK native ABIs are '$ACTUAL_ABIS', expected '$EXPECTED_ABIS_SORTED'."
  exit 1
fi

CERTS="$("$APKSIGNER_BIN" verify --print-certs "$APK")"
ACTUAL_CERT_SHA256="$(printf '%s\n' "$CERTS" \
  | sed -n 's/^Signer #1 certificate SHA-256 digest: //p' \
  | head -n1 | tr -d '[:space:]' | tr '[:upper:]' '[:lower:]')"
EXPECTED_CERT_SHA256="$(printf '%s' "$EXPECTED_CERT_SHA256" | tr -d ':[:space:]' | tr '[:upper:]' '[:lower:]')"
if [ -z "$ACTUAL_CERT_SHA256" ]; then
  echo "::error::Could not read a signing certificate from $APK. Is it signed?"
  exit 1
fi
if [ "$ACTUAL_CERT_SHA256" != "$EXPECTED_CERT_SHA256" ]; then
  echo "::error::$APK is signed with certificate $ACTUAL_CERT_SHA256, expected the pinned $EXPECTED_CERT_SHA256. Refusing to publish."
  exit 1
fi

echo "Verified $APK: versionName $ACTUAL_VERSION_NAME, versionCode $ACTUAL_VERSION_CODE, ABIs $ACTUAL_ABIS, signing certificate matches the pin."
