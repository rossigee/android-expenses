#!/usr/bin/env bash
#
# Sync the Gitea source into this mirror.
#
# The source of truth is the Gitea repository; this GitHub repository is the
# published copy the Zapstore catalog reads. The catalog's publisher check
# fetches raw.githubusercontent.com/<owner>/<repo>/HEAD/zapstore.yaml and
# accepts no other host, so the two have to say the same thing.
#
# The Gitea repository is private, so this runs with a read-only deploy key
# that is stored in this repository's secrets. The deploy key can read the
# source and nothing else.

set -euo pipefail

GITEA_REPO="${GITEA_REPO:-git.golder.lan:rossg/android-expenses}"
SOURCE_BRANCH="${SOURCE_BRANCH:-master}"

WORKDIR="$(mktemp -d)"
trap 'rm -rf "$WORKDIR"' EXIT

echo "cloning ${GITEA_REPO} (${SOURCE_BRANCH})"
git clone --quiet --depth 1 --branch "${SOURCE_BRANCH}" "${GITEA_REPO}" "${WORKDIR}/source"

# .github holds this workflow and its scripts, which are not part of the
# source, so that directory is left alone. Everything else mirrors the source
# tree exactly, including files the source deleted.
rsync -a --delete --exclude '.git' --exclude '.github' "${WORKDIR}/source/" "$(pwd)/"

if git diff --quiet --exit-code; then
  echo "the mirror is already in step with ${GITEA_REPO}"
  exit 0
fi

echo "the mirror was out of step, committing the difference"
git config user.name "github-actions[bot]"
git config user.email "41898282+github-actions[bot]@users.noreply.github.com"
git add -A
git commit -m "Sync with Gitea ${SOURCE_BRANCH}"
git push origin HEAD:main
