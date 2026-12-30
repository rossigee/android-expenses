#!/usr/bin/env bash
#
# Sync this repository into its public GitHub mirror.
#
# The Zapstore catalog reads zapstore.yaml from the mirror: its publisher
# check fetches raw.githubusercontent.com/<owner>/<repo>/HEAD/zapstore.yaml and
# accepts no other host, so the copy has to say the same thing as the source.
# The source of truth stays here.
#
# The push uses a GitHub deploy key, which can write to the mirror and nothing
# else. It is stored in this repository's secrets as MIRROR_PUSH_KEY.
#
# The mirror's own workflow lives in .github, which is not part of the source,
# so it is left alone.

set -euo pipefail

MIRROR_REPO="${MIRROR_REPO:-git@github.com:rossigee/android-expenses.git}"
MIRROR_BRANCH="${MIRROR_BRANCH:-main}"

# The host key of github.com, pinned rather than looked up, so a hijacked DNS
# answer cannot make the job push the source somewhere else. This is GitHub's
# published ed25519 host key.
GITHUB_HOST_KEY="github.com ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIOMqqnkVzrm0SdG6UOoqKLsabgH5C9okWi0dh2l9GKJl"

if [ -z "${MIRROR_PUSH_KEY:-}" ]; then
    echo "MIRROR_PUSH_KEY is not set, so the mirror cannot be synced" >&2
    exit 1
fi

WORKDIR="$(mktemp -d)"
trap 'rm -rf "$WORKDIR"' EXIT

umask 077
install -d -m 700 "${WORKDIR}/ssh"
printf '%s\n' "$MIRROR_PUSH_KEY" > "${WORKDIR}/ssh/id_ed25519"
printf '%s\n' "$GITHUB_HOST_KEY" > "${WORKDIR}/ssh/known_hosts"
chmod 600 "${WORKDIR}/ssh/id_ed25519" "${WORKDIR}/ssh/known_hosts"
export GIT_SSH_COMMAND="ssh -i ${WORKDIR}/ssh/id_ed25519 -o IdentitiesOnly=yes -o StrictHostKeyChecking=yes -o UserKnownHostsFile=${WORKDIR}/ssh/known_hosts"

# The committed tree, not the workspace: a build leaves outputs behind, and
# those have no business in the mirror.
mkdir -p "${WORKDIR}/source"
git archive --format=tar HEAD | tar -x -C "${WORKDIR}/source"

echo "cloning the mirror"
git clone --quiet --depth 1 --branch "${MIRROR_BRANCH}" "${MIRROR_REPO}" "${WORKDIR}/mirror"

copy_source() {
    # The mirror is the source tree, exactly: what the source deleted is
    # deleted here too. rsync is not in the job image, so the tree is removed
    # and copied with tar. .git and .github stay: the first is the mirror's
    # own history, the second holds the mirror's workflow, which is not part
    # of the source.
    local target="$1"
    find "${target}" -mindepth 1 -maxdepth 1 ! -name '.git' ! -name '.github' \
        -exec rm -rf {} +
    tar -C "${WORKDIR}/source" -cf - . | tar -C "${target}" -xf -
}

copy_source "${WORKDIR}/mirror"

cd "${WORKDIR}/mirror"
if git diff --quiet --exit-code; then
    echo "the mirror is already in step with $(git rev-parse --short HEAD)"
    exit 0
fi

git config user.name "golder-ci"
git config user.email "ci@golder.org"
git add -A
git commit -m "Sync with Gitea master"

# A push can lose a race with another one - the CI workflow and the release
# workflow both sync - so a rejected push is retried once with a fresh clone.
if ! git push origin HEAD:"${MIRROR_BRANCH}"; then
    echo "the push was rejected, retrying with a fresh clone"
    rm -rf "${WORKDIR}/mirror"
    git clone --quiet --depth 1 --branch "${MIRROR_BRANCH}" "${MIRROR_REPO}" "${WORKDIR}/mirror"
    copy_source "${WORKDIR}/mirror"
    cd "${WORKDIR}/mirror"
    git config user.name "golder-ci"
    git config user.email "ci@golder.org"
    git add -A
    git commit -m "Sync with Gitea master"
    git push origin HEAD:"${MIRROR_BRANCH}"
fi

echo "the mirror is in step with $(git rev-parse --short HEAD)"
