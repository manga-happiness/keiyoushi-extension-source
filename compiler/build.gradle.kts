// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, compiler/build.gradle.kts, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
plugins {
    kotlin("jvm")
    kotlin("plugin.serialization")
}

dependencies {
    implementation(libs.ksp.api)
    implementation(libs.kotlinpoet.ksp)
    implementation(libs.kotlin.json)
}
