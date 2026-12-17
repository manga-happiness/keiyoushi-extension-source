// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, core/src/main/kotlin/keiyoushi/source/FetchableBaseUrl.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
package keiyoushi.source

/** Base url preferences that take the urls from `fetchBaseUrls`. */
interface FetchableBaseUrl {
    fun update(urls: List<String>)
}
