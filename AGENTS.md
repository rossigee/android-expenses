# AGENTS.md - Android Expenses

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
