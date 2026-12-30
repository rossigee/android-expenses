# AGENTS.md - Android Expenses

## Zapstore listing

The app is listed in the Zapstore catalog as `org.golder.expenses`
(https://zapstore.dev/apps/org.golder.expenses). Publishing has three parts,
and all three have to be in place for the catalog to list a release.

### The GitHub mirror

`zapstore.yaml` names `https://github.com/rossigee/android-expenses` as the
repository. That is not a preference: the catalog's publisher check fetches
`raw.githubusercontent.com/<owner>/<repo>/HEAD/zapstore.yaml` and refuses any
other host, so a listing that names a Gitea repository can never be
whitelisted.

The source of truth stays on Gitea (`git.golder.lan/rossg/android-expenses`).
The GitHub repository is a published copy of it: same tree, no Gitea history.
After a change to `zapstore.yaml` the copy has to be refreshed, otherwise the
catalog keeps reading the old metadata:

```bash
git clone https://github.com/rossigee/android-expenses.git /tmp/mirror
rsync -a --delete --exclude .git /path/to/gitea/worktree/ /tmp/mirror/
cd /tmp/mirror && git add -A && git commit -m "Sync with Gitea master" && git push
```

### The NIP-C1 claim

The catalog only accepts a release whose APK certificate has an active claim
naming the publishing pubkey
(`npub1u0rdn4g56a90us8lhwf7vkwtxngun29ar6z0vra2u3f94fs5y0ysezjz7e`). The
claim is a Nostr event of kind 30509, signed by that pubkey, carrying the
signature of the release certificate over the message

```
Verifying at <created_at> until <expiry> that I control the following Nostr public key: <pubkey hex>
```

The current claim was published on 2026-12-30 and is valid until 2028-12-29.
Renew it before the end (the same procedure with a new `created_at` and
`expiry`); `zsp check` says whether a claim is still active. The keystore
from Vault is the only thing needed to produce the signature - the pubkey
itself signs through the NIP-46 bunker, so the Nostr secret key never has to
leave the signer.

### Publishing from CI

`.gitea/workflows/android-release.yml` publishes on every `v*` tag, using
`rossigee/zapstore-publish@v1` and the `ZAPSTORE_SIGN_WITH` bunker URL. The
bunker connection (`Gitea CI` in sovereignbunker) has to allow `sign_event`
for kinds 3063, 30063, 32267, 24242 and 30509; the kind 30509 permission is
what lets a claim be published.

## Runner constraints

The Gitea runner VMs have 6 GiB and their `act_runner` takes two jobs at once
(`capacity: 2` in the runner config). An Android build peaks at roughly 2.7 GiB
above the runner's own usage, so two of them on one VM kill both - the kernel's
OOM killer takes the Gradle JVM and the log stops in the middle of a task. The
three workflows therefore share a concurrency group and only one Android build
of this repository runs at a time. The memory settings live in
`gradle.properties`; the workflows must not set `org.gradle.jvmargs`
themselves, because Gradle reads that setting from the properties file and not
from the environment.

## Release Signing

Signed releases are built by `.gitea/workflows/android-release.yml` when a `v*` tag is pushed.

### Source of truth (Vault)

The release keystore shared by this app and sms2webhook is stored in Vault KV v2:

- **Path**: `infrastructure/android/app-release-signing`
- **Fields**: `keystore_base64` (PKCS#12, base64), `key_alias`, `key_store_password`, `key_password`
- **Alias**: `release-key`
- **Certificate SHA-256**: `4932517eaf4a0dc3191dd261301edb3ba786b08725fbcd4148011c281daa2533`

Read with a Vault token that has access to `infrastructure/android/*` (e.g. the `winston-admin` AppRole). Never print, commit, or paste secret values. Write secret values to files/stdin only.

### CI consumption (Gitea repo secrets)

The release workflow reads these Gitea repository secrets for `rossg/android-expenses`:

| Secret | Vault field |
|--------|-------------|
| `SIGNING_KEY` | `keystore_base64` |
| `KEY_ALIAS` | `key_alias` |
| `KEY_STORE_PASSWORD` | `key_store_password` |
| `KEY_PASSWORD` | `key_password` |

See `docs/ci-cd.md` for the workflow details. Never commit keystore files, base64 keystore material, or passwords.

### App ID

The app ID is `org.golder.expenses`; releases up to `v0.5.16` used `com.expenses`. Android treats them as separate apps, so sync unsent expenses in the old app before removing it. The Kotlin package and namespace remain `com.expenses`.

### Release notes

Releases up to `v0.5.16` were signed with other keys. Installs of those cannot upgrade to a build signed with this key: sync unsent expenses, uninstall, then install.

`v0.2.0` was debug-signed. The first release-signed APK cannot upgrade a debug-signed install; testers must uninstall the debug build before installing a release-signed build.
