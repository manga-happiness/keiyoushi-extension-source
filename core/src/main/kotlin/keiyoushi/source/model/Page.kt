// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, core/src/main/kotlin/keiyoushi/source/model/Page.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
package keiyoushi.source.model

/** A page as sources build it. See the lib's `Page` for what each member means. */
class Page(
    val index: Int,
    val url: String = "",
    var imageUrl: String? = null,
    var musicKey: String? = null,
)
