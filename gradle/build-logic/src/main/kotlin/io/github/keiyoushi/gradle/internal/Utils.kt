// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, gradle/build-logic/src/main/kotlin/io/github/keiyoushi/gradle/internal/Utils.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
package io.github.keiyoushi.gradle.internal

import io.github.keiyoushi.gradle.api.dsl.ExtensionDeeplink
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.ListProperty
import org.gradle.kotlin.dsl.newInstance

internal fun addDeeplink(
    objects: ObjectFactory,
    deeplinks: ListProperty<ExtensionDeeplink>,
    block: ExtensionDeeplink.() -> Unit,
) {
    deeplinks.add(objects.newInstance<ExtensionDeeplink>().apply(block))
}
