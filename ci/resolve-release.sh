#!/usr/bin/env bash
# Decide whether this run is a release, and prove the release is
# consistent before anything is built. Copied from WayOut's release
# road and adapted to HWA Converter's multi-ABI assets.
#
# Why the road exists: a release created by hand in the web UI is
# authored by the user account, even when the workflow later uploads
# APKs into it. A release created by the workflow with the built-in
# GITHUB_TOKEN is authored by github-actions[bot], which is the
# public proof that GitHub Actions built and published it. So the
# release is never created by hand. Either push a v* tag, or run the
# workflow manually from the Actions tab and type the version; the
# workflow then creates the tag and the release itself.
#
# The release notes are read from docs/releases/<version>.md,
# committed with the version bump. A release run without that file
# fails here, before any build, as does a version that disagrees
# with the code or with the README download links, and a release
# that already exists under any author other than
# github-actions[bot].
#
# Inputs come from the environment: INPUT_VERSION (manual runs),
# GITHUB_REF_TYPE, GITHUB_REF_NAME, and the ci/build-config.env
# values loaded by ci/load-config.sh. Results go to GITHUB_OUTPUT
# and GITHUB_ENV when set, and to stdout otherwise.
set -euo pipefail

emit_output() {
  if [ -n "${GITHUB_OUTPUT:-}" ]; then
    echo "$1=$2" >> "$GITHUB_OUTPUT"
  else
    echo "output $1=$2"
  fi
}

emit_env() {
  if [ -n "${GITHUB_ENV:-}" ]; then
    echo "$1=$2" >> "$GITHUB_ENV"
  else
    echo "env $1=$2"
  fi
}

VERSION=""
if [ "${GITHUB_REF_TYPE:-}" = "tag" ]; then
  VERSION="${GITHUB_REF_NAME:-}"
elif [ -n "${INPUT_VERSION:-}" ]; then
  VERSION="${INPUT_VERSION}"
fi

# The code's own version, read from the one place it is declared.
VERSION_NAME="$(sed -n 's/.*versionName = "\([^"]*\)".*/\1/p' app/build.gradle.kts | head -n1)"
VERSION_CODE="$(sed -n 's/.*versionCode = \([0-9][0-9]*\).*/\1/p' app/build.gradle.kts | head -n1)"
if [ -z "$VERSION_NAME" ] || [ -z "$VERSION_CODE" ]; then
  echo "::error::Could not read versionName and versionCode from app/build.gradle.kts."
  exit 1
fi
emit_output version_name "$VERSION_NAME"
emit_output version_code "$VERSION_CODE"
emit_env VERSION_NAME "$VERSION_NAME"
emit_env VERSION_CODE "$VERSION_CODE"

if [ -z "$VERSION" ]; then
  emit_output release false
  emit_output version ""
  echo "Debug build, no release. Code version is $VERSION_NAME ($VERSION_CODE)."
  exit 0
fi

case "$VERSION" in
  v[0-9]*.[0-9]*.[0-9]*) ;;
  *)
    echo "::error::Version must look like v1.7.6.2, got: $VERSION"
    exit 1
    ;;
esac
case "$VERSION" in
  *[!A-Za-z0-9._-]*)
    echo "::error::Version contains characters a tag cannot carry here: $VERSION"
    exit 1
    ;;
esac

if [ "$VERSION" != "v$VERSION_NAME" ]; then
  echo "::error::Release version $VERSION does not match versionName $VERSION_NAME in app/build.gradle.kts. Bump the code version, or run the version that matches it."
  exit 1
fi

NOTES="docs/releases/${VERSION}.md"
if [ ! -s "$NOTES" ]; then
  echo "::error::Release notes file $NOTES is missing or empty. Commit the plain release notes there with the version bump, then run again."
  exit 1
fi

# Both READMEs carry per-version download links. A release whose
# README links still point at the previous version would send every
# reader to the old APKs, so every asset link must already name
# this version in both files.
ALL_ABIS="$(printf '%s,%s' "${RELEASE_ABIS_MAIN:?run ci/load-config.sh first}" "${RELEASE_ABIS_LEGACY:?run ci/load-config.sh first}" | tr ',' ' ')"
for abi in $ALL_ABIS; do
  asset="${ASSET_PREFIX:?run ci/load-config.sh first}-${VERSION}-${abi}.apk"
  for readme in README.md README.fa.md; do
    if ! grep -Fq "releases/download/${VERSION}/${asset}" "$readme"; then
      echo "::error::$readme has no download link for $asset. Update the README download links to $VERSION in the version bump commit."
      exit 1
    fi
  done
done

# An existing release by anyone other than the bot can never become
# bot-authored by uploading into it, so refuse before building. The
# publish step checks again; this early check only saves the build.
# A failed lookup is not proof of absence, so it does not fail here.
AUTHOR=""
if AUTHOR="$(gh release view "$VERSION" --json author --jq .author.login 2>/dev/null)"; then
  if [ "$AUTHOR" != "github-actions[bot]" ]; then
    echo "::error::Release $VERSION already exists and was created by $AUTHOR, not github-actions[bot]. Delete the release only (keep the tag), then re-run this workflow so the bot creates it."
    exit 1
  fi
  echo "Bot-created release $VERSION already exists; its assets and notes will be refreshed."
elif [ "${GITHUB_REF_TYPE:-}" != "tag" ]; then
  if git ls-remote --exit-code origin "refs/tags/${VERSION}" >/dev/null 2>&1; then
    echo "::error::Tag $VERSION already exists but no bot-created release was found for it. Delete the tag, or re-run the workflow run that the tag push started."
    exit 1
  fi
fi

emit_output release true
emit_output version "$VERSION"
emit_env RELEASE_VERSION "$VERSION"
echo "Release build: $VERSION (versionCode $VERSION_CODE), notes from $NOTES"
