#!/usr/bin/env bash
# Load ci/build-config.env into the workflow environment, after
# checking every required value is present and well formed. The
# changeable build values live in that file, not in the workflow,
# so bumping a pinned engine or renaming a release asset is a
# normal commit, never a workflow edit.
set -euo pipefail

CONFIG="ci/build-config.env"
if [ ! -f "$CONFIG" ]; then
  echo "::error::$CONFIG is missing."
  exit 1
fi

REQUIRED_KEYS="
FFMPEGKIT_VERSION
FFMPEGKIT_AAR
FFMPEGKIT_URL
FFMPEGKIT_SHA256
LEGACY_FFMPEGKIT_VERSION
LEGACY_FFMPEGKIT_AAR
LEGACY_FFMPEGKIT_URL
LEGACY_FFMPEGKIT_SHA256
ASSET_PREFIX
RELEASE_ABIS_MAIN
RELEASE_ABIS_LEGACY
EXPECTED_SIGNING_CERT_SHA256
JAVA_VERSION
GRADLE_VERSION
"

declare -A VALUES=()
while IFS= read -r line || [ -n "$line" ]; do
  line="${line%$'\r'}"
  case "$line" in
    ""|"#"*) continue ;;
  esac
  key="${line%%=*}"
  value="${line#*=}"
  if [ "$key" = "$line" ] || [ -z "$key" ] || [ -z "$value" ]; then
    echo "::error::Malformed line in $CONFIG: $line"
    exit 1
  fi
  case "
$REQUIRED_KEYS
" in
    *"
$key
"*) ;;
    *)
      echo "::error::Unknown key $key in $CONFIG. Add it to ci/load-config.sh first if it is intentional."
      exit 1
      ;;
  esac
  case "$value" in
    *[[:space:]]*)
      echo "::error::Value for $key in $CONFIG contains whitespace: $value"
      exit 1
      ;;
  esac
  if [ -n "${VALUES[$key]:-}" ]; then
    echo "::error::Duplicate key $key in $CONFIG."
    exit 1
  fi
  VALUES["$key"]="$value"
done < "$CONFIG"

for key in $REQUIRED_KEYS; do
  if [ -z "${VALUES[$key]:-}" ]; then
    echo "::error::$CONFIG has no $key entry."
    exit 1
  fi
done

for key in FFMPEGKIT_SHA256 LEGACY_FFMPEGKIT_SHA256 EXPECTED_SIGNING_CERT_SHA256; do
  if ! printf '%s' "${VALUES[$key]}" | grep -Eq '^[0-9a-f]{64}$'; then
    echo "::error::$key in $CONFIG must be 64 lowercase hex characters, got: ${VALUES[$key]}"
    exit 1
  fi
done

for key in $REQUIRED_KEYS; do
  if [ -n "${GITHUB_ENV:-}" ]; then
    echo "$key=${VALUES[$key]}" >> "$GITHUB_ENV"
  else
    echo "$key=${VALUES[$key]}"
  fi
done
echo "Loaded $CONFIG: FFmpegKit ${VALUES[FFMPEGKIT_VERSION]}, legacy ${VALUES[LEGACY_FFMPEGKIT_VERSION]}, assets ${VALUES[ASSET_PREFIX]}-<version>-<abi>.apk"
