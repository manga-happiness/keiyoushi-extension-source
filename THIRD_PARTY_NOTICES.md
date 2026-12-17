# Third-party notices

The root MIT license applies to original Manga Happiness code. It does not
replace the terms of adapted upstream code or of the dependencies the build
bundles.

## Keiyoushi extensions-source

- Upstream: https://github.com/keiyoushi/extensions-source
- Reference: `f8f1cfa97451f0920ede37d9c9e092fc859abe65` (also in `upstream.properties`)
- Attribution: Keiyoushi extensions-source and its contributors, including the
  Tachiyomi extensions contributors whose work the project continues.
- Terms: Apache License 2.0; the license text is in `LICENSES/Apache-2.0.txt`.
- Paths, kept at their upstream paths: `core/`, `stub/`, `compiler/`,
  `lint-rules/`, `common/`, `gradle/` (the wrapper, the version catalogs and
  `gradle/build-logic/`), `build.gradle.kts`, `settings.gradle.kts`,
  `gradle.properties`, `gradlew`, `gradlew.bat`, `.editorconfig` and
  `.gitattributes`.
- Adaptations: the build infrastructure, the extension runtime library (`core`),
  the application stubs, the source processor and the lint rules, copied with
  the smallest changes needed for a repository with a single extension, and the
  extension index format and publication script. Each adapted file names its
  upstream path, the reference above and its modifications in its SPDX header,
  or in `REUSE.toml` when its format has no comments.

## Lucide

- Upstream: https://github.com/lucide-icons/lucide
- Use: the extension icon (`src/all/mangahappiness/res/mipmap-*/ic_launcher.png`) is the Manga Happiness logo,
  which draws Lucide's `library-big` icon.
- Terms: ISC License; the license text is in `LICENSES/Lucide-ISC.txt`.
