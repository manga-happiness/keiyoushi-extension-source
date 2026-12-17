# Manga Happiness extension for Komikku and Mihon

This repository builds one Android extension, `src/all/mangahappiness`, that reads a
Manga Happiness server through its reading API v1 (`/api/reading/v1`). Its build
infrastructure is adapted from Keiyoushi extensions-source at the revision in
`upstream.properties`.

## Scope

- The extension only reads: it sends `GET` requests under `/api/reading/v1/` and
  nothing else. It never records progress, admits downloads, reads online through
  the server's runner, tracks reading or calls any other server route. It shows the
  key owner's personal library works that have chapters downloaded on the server (`downloaded=true` on every list
  and search request) and only those chapters.
- There is no "latest" list and no filter. Hiding NSFW works filters only the page
  the server returned, never queries again, and starts on.
- Errors are failures with their own message per API `code`; never return an empty
  result in place of a failure.

## Identity

- The source is "Manga Happiness", language `all`, ID `1883543231580039803` (the
  first 8 MD5 bytes of `manga happiness/all/1`, big-endian, sign bit cleared). The
  package is `eu.kanade.tachiyomi.extension.all.mangahappiness`. Neither ever changes;
  another server instance gets a new source with a new ID.
- Stored references are the API's opaque IDs: `SManga.url` is the work `id` and
  `SChapter.url` the chapter `id`, never an address, prefix, key or API path. URLs are
  built from the OpenAPI path templates with one encoded segment per ID, and links the
  API returns resolve against the API base ending in `/api/reading/v1/`.
- The extension targets extension library 1.6 and declares mixed content.

## Server connection

- The server address accepts only `http` and `https`, with or without the deployment
  prefix, and ignores a final slash.
- The API key travels only in the `X-API-Key` header, added by a network interceptor
  only for the scheme, host and port of the configured address (covers, images and
  every redirect hop included). Never put the key in a URL, a cookie, another header
  or a log, and never send `Authorization`. The client uses `Dns.SYSTEM`.

## Keiyoushi adaptations

- `core`, `stub`, `compiler`, `lint-rules`, `common`, `gradle/` and the root Gradle
  files are copies of the pinned revision with the smallest possible changes. Every
  adapted file states `SPDX-License-Identifier: Apache-2.0`, its upstream path, the
  pinned revision and its changes in a header, or in `REUSE.toml` when its format has
  no comments. `./gradlew provenanceCheck` (part of `check`) enforces it.
- Moving to another Keiyoushi revision is a change of its own: it updates
  `upstream.properties`, the copied files and their headers, and `THIRD_PARTY_NOTICES.md`.
- Original code is MIT (`LICENSE`); never relabel adapted code as MIT only. The APK
  and every release carry `LICENSE`, `THIRD_PARTY_NOTICES.md` and the license texts it cites in `LICENSES/`.

## Publication

- Every published APK and JAR is signed by the one permanent key kept in the GitHub
  Actions secrets; its SHA-256 certificate fingerprint is in `publish.properties`, and
  publication refuses an APK signed by any other key. The key and its passwords never
  enter Git, logs or artifacts. Builds without the key use the debug signature and are
  never published.
- `publish.yml` runs only on `master` after the checks pass. It publishes a version
  once, as release `v1.6.<versionCode>` with the APK, the JAR and the license notices,
  and updates `index.pb` on the `repo` branch. Published files never change. A content
  change needs a higher `versionCode`; the same `versionCode` with another content hash
  fails.

## Work conventions

- Use Java 25 and the Gradle wrapper. Planning artifacts (`openspec/` and the
  `openspec-*` skills) stay out of Git.
- Commit messages and pull request titles follow Conventional Commits 1.0.0 in English;
  one kind of change per commit. The main branch is `master`.
- Public documentation is in English and covers only installing, using and
  contributing: `README.md` and `CONTRIBUTING.md`. Never add architecture or design
  documents; permanent rules go in this file.

Outside CI the Keiyoushi build runs `spotlessApply` before compiling; with `CI=true` it
runs `spotlessCheck` instead and never rewrites files. Check commands run with `CI=true`.

| Purpose               | Command                                                        |
| --------------------- | -------------------------------------------------------------- |
| Checks (no rewriting) | `CI=true ./gradlew spotlessCheck check assembleRelease`         |
| Format fix            | `./gradlew spotlessApply`                                      |
| Script tests          | `python -m unittest discover -s scripts -p "test_*.py"`        |
