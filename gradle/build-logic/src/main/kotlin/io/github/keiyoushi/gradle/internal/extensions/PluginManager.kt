// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, gradle/build-logic/src/main/kotlin/io/github/keiyoushi/gradle/internal/extensions/PluginManager.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
package io.github.keiyoushi.gradle.internal.extensions

import org.gradle.api.Project
import org.gradle.api.plugins.PluginManager
import org.gradle.api.provider.Provider
import org.gradle.plugin.use.PluginDependency

internal fun Project.plugins(block: PluginManager.() -> Unit) {
    pluginManager.apply(block)
}

internal fun PluginManager.alias(notation: Provider<PluginDependency>) {
    apply(notation.get().pluginId)
}
