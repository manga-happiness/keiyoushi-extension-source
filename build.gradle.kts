// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, build.gradle.kts, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: applies the base plugin, keeps module build outputs out of the root Spotless targets and adds
// provenanceCheck to check.
buildscript {
    dependencies {
        classpath(libs.kotlin.gradle)
    }
}

plugins {
    base
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.serialization) apply false

    alias(kei.plugins.spotless)
}

val buildLogic: IncludedBuild = gradle.includedBuild("build-logic")
tasks {
    listOf("clean", "spotlessApply", "spotlessCheck").forEach { task ->
        named(task) {
            dependsOn(buildLogic.task(":$task"))
        }
    }
}

// The root Spotless targets reach into src/. Their walk skips every build directory, so it never reads module
// outputs while a parallel build writes them
fun rootTarget(vararg patterns: String) = fileTree(rootDir) {
    include(*patterns)
    exclude("**/build/**", "**/.gradle/**")
}
spotless {
    kotlin { target(rootTarget("src/**/*.kt", "*.kts")) }
    java { target(rootTarget("src/**/*.java")) }
    format("gradle") { target(rootTarget("*.gradle")) }
    format("xml") { target(rootTarget("src/**/*.xml")) }
}

// Every file adapted from Keiyoushi keeps its Apache-2.0 header, naming its upstream path and the pinned revision
val provenanceCheck by tasks.registering(Exec::class) {
    description = "Checks the headers of the files adapted from Keiyoushi against upstream.properties."
    group = "verification"
    val python = if (System.getProperty("os.name").startsWith("Windows")) "python" else "python3"
    commandLine(python, "-I", "scripts/provenance.py")
}
tasks.named("check") {
    dependsOn(provenanceCheck)
}
