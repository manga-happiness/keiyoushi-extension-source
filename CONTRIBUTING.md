# Contributing

## Requirements

- Java 25 (Temurin) and the Android SDK, with `ANDROID_HOME` set. The build downloads the Android platform it
  compiles against when it is missing.
- Python 3.11 or newer, for the provenance check and the publication scripts.

## Commands

Outside CI the build runs `spotlessApply` before compiling, as Keiyoushi's does. With `CI=true` it checks the
style instead and never rewrites files, which is how the checks run.

| Purpose                         | Command                                                 |
| ------------------------------- | ------------------------------------------------------- |
| Every check, as CI runs it      | `CI=true ./gradlew spotlessCheck check assembleRelease`  |
| Format fix                      | `./gradlew spotlessApply`                               |
| Extension unit tests            | `CI=true ./gradlew :src:all:mangahappiness:test`        |
| Provenance of adapted files     | `./gradlew provenanceCheck`                             |
| Script tests                    | `python -m unittest discover -s scripts -p "test_*.py"` |

On PowerShell, set `$env:CI = "true"` before the command instead of the `CI=true` prefix. Keep `gradlew` executable
in Git (`git add --chmod=+x gradlew`).

## Changing the extension

- Raise `versionCode` in `src/all/mangahappiness/build.gradle.kts` for every change to what the extension ships:
  code, resources, dependencies or the copied Keiyoushi modules. Publication fails when a build differs from the one
  already published under the same `versionCode`.
- Never change the source name, language or ID, nor the package: the app's library, downloads and backups depend on
  them. `SourceIdentityTest` fails when they move.
- The client reads only the fields it needs and ignores the others. When the reading API grows, refresh the copy of
  its contract in `src/all/mangahappiness/test-resources/reading-api-v1/openapi.json` from the Manga Happiness
  repository and update the commit named in `ReadingApiContractTest`.
- Commit messages and pull request titles follow Conventional Commits 1.0.0 in English.

## The API key and app backups

The API key preference is named `__PRIVATE_api_key`. Komikku v1.14.2 leaves source preferences whose names start
with `__PRIVATE_` out of its backups unless the user includes private preferences:
`app/src/main/java/eu/kanade/tachiyomi/data/backup/create/creators/PreferenceBackupCreator.kt` (`createSource`
filters with `Preference.isPrivate`) and `core/common/src/main/kotlin/tachiyomi/core/common/preference/Preference.kt`
(`PRIVATE_PREFIX = "__PRIVATE_"`), both at tag `v1.14.2` of https://github.com/komikku-app/komikku. Do not rename it.

## Moving to another Keiyoushi revision

Every file under `core/`, `stub/`, `compiler/`, `lint-rules/`, `common/` and `gradle/`, and the root Gradle files,
is a copy of Keiyoushi extensions-source at the revision in `upstream.properties`.

1. Read the new revision from a local checkout with `git -C <checkout> show <revision>:<path>`; copy each changed
   file to the same path and keep its header, with the new revision and its `Changes:` line.
2. Update `upstream.properties`, the comments of `REUSE.toml` for files without comments, and
   `THIRD_PARTY_NOTICES.md`.
3. Run every check. `./gradlew provenanceCheck` fails for any adapted file that still cites another revision or lost
   its header.
4. Raise `versionCode`: the copied modules ship inside the APK.

Make it a change of its own, never mixed with changes to the extension.

## Publishing

Every push to `master` runs the checks and then `publish.yml`, which publishes only a `versionCode` the store does
not have yet: the release `v1.6.<versionCode>` with the APK, the JAR and the license notices, then `index.pb`,
`index.json` and `release-assets.json` on the `repo` branch. Running the Publish workflow by hand only simulates it.

The signing key is created once and never changes, because Android only updates an extension signed by the same key:

1. Create it: `keytool -genkeypair -v -keystore signingkey.jks -alias <alias> -keyalg RSA -keysize 4096 -validity 36500`.
2. Store the repository secrets `SIGNING_KEY` (the keystore in base64), `ALIAS`, `KEY_STORE_PASSWORD` and
   `KEY_PASSWORD`.
3. Build a release with the key in the repository root and record the certificate fingerprint as `signing.sha256`
   in `publish.properties`, as `apksigner verify --print-certs` prints it in `Signer #1 certificate SHA-256 digest`.
4. Keep an offline backup of `signingkey.jks` and its passwords, and delete the local copy: it never enters Git.
   Losing the key means publishing under a new package name and a new store.
