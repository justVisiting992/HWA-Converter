#!/usr/bin/env bash
# The single publish step. Creates the release with the built-in
# GITHUB_TOKEN so its author is github-actions[bot], the public
# proof that GitHub Actions built and published it, and uploads
# every ABI asset in that same create. There is no generated-notes
# fallback and no second job racing to create the release: the main
# and legacy builds hand their APKs to this one step as artifacts.
#
# Copied from WayOut's publish step, adapted to HWA Converter's
# four assets. A release that already exists under any other author
# is refused, never silently uploaded into. A bot-created release
# is refreshed in place, which makes re-running a failed publish
# safe. On a manual run the tag is created here, pointing at the
# commit that was built; on a tag run the pushed tag is used.
#
# Usage: ci/publish-release.sh <dist-dir>
# Environment: RELEASE_VERSION, GITHUB_REF_TYPE, GITHUB_SHA,
# GH_TOKEN, and the ci/build-config.env values.
set -euo pipefail

DIST="${1:?usage: ci/publish-release.sh <dist-dir>}"
VERSION="${RELEASE_VERSION:?RELEASE_VERSION is not set}"
NOTES="docs/releases/${VERSION}.md"
if [ ! -s "$NOTES" ]; then
  echo "::error::Release notes file $NOTES is missing or empty."
  exit 1
fi

ALL_ABIS="$(printf '%s,%s' "${RELEASE_ABIS_MAIN:?run ci/load-config.sh first}" "${RELEASE_ABIS_LEGACY:?run ci/load-config.sh first}" | tr ',' ' ')"
APKS=()
for abi in $ALL_ABIS; do
  asset="$DIST/${ASSET_PREFIX:?run ci/load-config.sh first}-${VERSION}-${abi}.apk"
  if [ ! -f "$asset" ]; then
    echo "::error::Expected release asset is missing: $asset"
    exit 1
  fi
  APKS+=("$asset")
done
# Nothing extra may ride along into the release.
shopt -s nullglob
for found in "$DIST"/*.apk; do
  known=false
  for asset in "${APKS[@]}"; do
    [ "$found" = "$asset" ] && known=true
  done
  if [ "$known" != true ]; then
    echo "::error::Unexpected APK in $DIST: $found. Refusing to publish it."
    exit 1
  fi
done

PRE=()
case "$VERSION" in
  *-*) PRE=(--prerelease) ;;
esac

if AUTHOR="$(gh release view "$VERSION" --json author --jq .author.login 2>/dev/null)"; then
  if [ "$AUTHOR" != "github-actions[bot]" ]; then
    echo "::error::Release $VERSION already exists and was created by $AUTHOR, not github-actions[bot]. Delete the release only (keep the tag), then re-run this workflow so the bot creates it."
    exit 1
  fi
  echo "Bot-created release already exists, refreshing assets and notes."
  gh release upload "$VERSION" "${APKS[@]}" --clobber
  if [ "${#PRE[@]}" -gt 0 ]; then
    gh release edit "$VERSION" --title "HWA Converter $VERSION" --notes-file "$NOTES" --prerelease
  else
    gh release edit "$VERSION" --title "HWA Converter $VERSION" --notes-file "$NOTES" --prerelease=false
  fi
else
  TARGET=()
  if [ "${GITHUB_REF_TYPE:-}" != "tag" ]; then
    if git ls-remote --exit-code origin "refs/tags/${VERSION}" >/dev/null 2>&1; then
      echo "::error::Tag $VERSION already exists but no release does. Delete the tag, or re-run the workflow run that the tag push started."
      exit 1
    fi
    TARGET=(--target "${GITHUB_SHA:?GITHUB_SHA is not set}")
  fi
  gh release create "$VERSION" \
    --title "HWA Converter $VERSION" \
    --notes-file "$NOTES" \
    "${PRE[@]}" \
    "${TARGET[@]}" \
    "${APKS[@]}"
fi

gh release view "$VERSION" --json author,tagName,isPrerelease,url
