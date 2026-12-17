// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, gradle/build-logic/src/main/kotlin/io/github/keiyoushi/gradle/api/dsl/KeiyoushiThemeExtension.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
package io.github.keiyoushi.gradle.api.dsl

import io.github.keiyoushi.gradle.internal.addDeeplink
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import javax.inject.Inject

abstract class KeiyoushiThemeExtension @Inject constructor(
    private val objects: ObjectFactory,
) {
    abstract val baseVersionCode: Property<Int>

    abstract val deeplinks: ListProperty<ExtensionDeeplink>

    fun deeplink(block: ExtensionDeeplink.() -> Unit) = addDeeplink(objects, deeplinks, block)
}
