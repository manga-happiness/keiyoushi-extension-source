// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, gradle/build-logic/src/main/kotlin/io/github/keiyoushi/gradle/api/DeeplinkFilter.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
package io.github.keiyoushi.gradle.api

import java.io.Serializable

data class DeeplinkFilter(
    val hosts: List<String>,
    val pathPatterns: List<String>,
) : Serializable
