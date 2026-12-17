#!/usr/bin/env bash
# Verify every expected release APK in a directory with
# ci/verify-apk.sh: badging versionName and versionCode, exact
# native ABI set, and the pinned signing certificate.
#
# Usage: ci/verify-dist.sh <dist-dir> <abi-list>
#   <abi-list> is comma separated, for example arm64-v8a,x86_64,universal.
#   The universal APK must contain exactly the non-universal ABIs
#   of the main edition, so its expected set is read from
#   RELEASE_ABIS_MAIN in ci/build-config.env.
# Environment: RELEASE_VERSION, VERSION_NAME, VERSION_CODE, and the
# ci/build-config.env values loaded by ci/load-config.sh.
set -euo pipefail

DIST="${1:?usage: ci/verify-dist.sh <dist-dir> <abi-list>}"
ABI_LIST="${2:?usage: ci/verify-dist.sh <dist-dir> <abi-list>}"
VERSION="${RELEASE_VERSION:?RELEASE_VERSION is not set}"

IFS=',' read -ra ABIS <<< "$ABI_LIST"
for abi in "${ABIS[@]}"; do
  apk="$DIST/${ASSET_PREFIX:?run ci/load-config.sh first}-${VERSION}-${abi}.apk"
  expected="$abi"
  if [ "$abi" = "universal" ]; then
    expected="$(printf '%s' "${RELEASE_ABIS_MAIN:?run ci/load-config.sh first}" \
      | tr ',' '\n' | grep -v '^universal$' | paste -sd, -)"
  fi
  bash ci/verify-apk.sh "$apk" \
    "${VERSION_NAME:?VERSION_NAME is not set}" \
    "${VERSION_CODE:?VERSION_CODE is not set}" \
    "$expected" \
    "${EXPECTED_SIGNING_CERT_SHA256:?run ci/load-config.sh first}"
done
