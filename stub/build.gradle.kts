// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, stub/build.gradle.kts, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
plugins {
    alias(libs.plugins.android.library)

    alias(kei.plugins.android.base)
    alias(kei.plugins.spotless)
}

android {
    namespace = "eu.kanade.tachiyomi.extensions"
}

dependencies {
    compileOnly(libs.okhttp.core)
    compileOnly(libs.kotlin.json)
}
