// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, stub/src/main/java/eu/kanade/tachiyomi/source/model/FilterList.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
package eu.kanade.tachiyomi.source.model

@Suppress("Unused", "JavaDefaultMethodsNotOverriddenByDelegation")
data class FilterList(val list: List<Filter<*>>) : List<Filter<*>> by list {

    constructor(vararg fs: Filter<*>) : this(if (fs.isNotEmpty()) fs.asList() else emptyList())
}
