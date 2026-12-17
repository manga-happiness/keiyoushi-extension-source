// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, gradle/build-logic/settings.gradle.kts, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
dependencyResolutionManagement {
    @Suppress("UnstableApiUsage")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    versionCatalogs {
        create("libs") {
            from(files("../libs.versions.toml"))
        }
        create("kei") {
            from(files("../kei.versions.toml"))
        }
    }
}

rootProject.name = "build-logic"
