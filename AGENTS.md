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

The copy is kept in step by the CI, not by hand: the Android CI workflow
syncs it on every push to master, and the release workflow syncs it before it
publishes, because the relay's publisher check reads the mirror while it
accepts the release. `tools/sync-github-mirror.sh` does the work; it pushes
with a GitHub deploy key that can write to the mirror and nothing else. The
key lives in the Gitea repository's secrets as `MIRROR_PUSH_KEY`.

The releases on the mirror are the mirror's own business: its workflow takes
the versions from the Zapstore relay and the APKs from the Blossom CDN, both
of which are public. The GitHub-hosted runners cannot resolve the internal
Gitea host, so the sync has to come from the Gitea side.

The release workflow checks the mirror before it publishes: the catalog
compares the pubkey in the mirror's `zapstore.yaml` with the key the release
is published with, and a stale mirror would make the relay refuse the
publish with an error that says nothing about the cause.

### The NIP-C1 claim

The catalog only accepts a release whose APK certificate has an active claim
naming the publishing pubkey
(`npub1u0rdn4g56a90us8lhwf7vkwtxngun29ar6z0vra2u3f94fs5y0ysezjz7e`). The
claim is a Nostr event of kind 30509, signed by that pubkey, carrying the
signature of the release certificate over the message

```
Verifying at <created_at> until <expiry> that I control the following Nostr public key: <pubkey hex>
```

The claim lasts two years and is renewed by the machine, not by hand:
`tools/zapstore-claim/ZapstoreClaim.java` reads the keystore, signs the
proof message with the release key and verifies the signature against the
certificate before it prints anything, and the publish action signs the
proof with the Nostr identity and sends it to the relay. The release
workflow does this before every release, and
`.gitea/workflows/android-zapstore-claim.yml` does it once a month for a
repository that does not release often. The proof is a replaceable event, so
a fresh one replaces the old one and the claim never expires.

`zsp check` says whether a claim is still active.

### Publishing from CI

`.gitea/workflows/android-release.yml` publishes on every `v*` tag, using
`rossigee/zapstore-publish@v1` and the `ZAPSTORE_SIGN_WITH` bunker URL. The
bunker connection (`Gitea CI` in sovereignbunker) has to allow `sign_event`
for kinds 3063, 30063, 32267, 24242 and 30509; the kind 30509 permission is
what lets a claim be published. The action signs the claim and the release
events, uploads the APK to Blossom and waits for the relay to accept them.

## Runner constraints

The Gitea runner VMs have 6 GiB and their `act_runner` takes two jobs at once
(`capacity: 2` in the runner config). An Android build peaks at roughly 2.7 GiB
above the runner's own usage, so two of them on one VM kill both - the kernel's
OOM killer takes the Gradle JVM and the log stops in the middle of a task. The
runner image is being changed to run one job per VM
(`rossgolderltd/infra-platform#167`), and until that image is rolled out the
workflows of this repository serialise themselves.

The workflows share a concurrency group, and there is one workflow with two
jobs (`build` and `sign`) rather than two workflows: Gitea does not queue the
jobs of a concurrency group, it cancels the one that is waiting when a newer
one arrives. Two workflows in one group would therefore mean that one of them
never ran.

The memory settings live in `gradle.properties`; the workflows must not set
`org.gradle.jvmargs` themselves, because Gradle reads that setting from the
properties file and not from the environment.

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
