// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, core/src/main/kotlin/keiyoushi/source/model/UrlWithoutDomain.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
package keiyoushi.source.model

import java.net.URI
import java.net.URISyntaxException

/**
 * [orig] without its scheme and domain.
 *
 * Discouraged: only use it to keep existing `setUrlWithoutDomain` behaviour. New sources should store the
 * id or slug in `url` instead of a full or relative URL, and keep any other data they need in `memo`.
 */
fun getUrlWithoutDomain(orig: String): String = try {
    val uri = URI(orig.replace(" ", "%20"))
    buildString {
        append(uri.path)
        uri.query?.let { append('?').append(it) }
        uri.fragment?.let { append('#').append(it) }
    }
} catch (_: URISyntaxException) {
    orig
}
