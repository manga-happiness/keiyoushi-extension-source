// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, gradle/build-logic/src/main/kotlin/io/github/keiyoushi/gradle/api/dsl/ExtensionDeeplink.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
package io.github.keiyoushi.gradle.api.dsl

import org.gradle.api.provider.ListProperty

abstract class ExtensionDeeplink {
    abstract val hosts: ListProperty<String>
    abstract val pathPatterns: ListProperty<String>

    fun host(host: String) {
        hosts.add(host)
    }

    fun path(pattern: String) {
        pathPatterns.add(pattern)
    }
}
