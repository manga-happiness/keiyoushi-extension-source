// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, stub/src/main/java/eu/kanade/tachiyomi/source/ConfigurableSource.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
package eu.kanade.tachiyomi.source

import androidx.preference.PreferenceScreen

@Suppress("Unused")
interface ConfigurableSource {

    fun setupPreferenceScreen(screen: PreferenceScreen)
}
