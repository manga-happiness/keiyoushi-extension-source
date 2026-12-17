// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, core/src/main/kotlin/keiyoushi/source/model/MangasPage.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
package keiyoushi.source.model

/**
 * A page of manga as sources build it. See the lib's `MangasPage` for what it means.
 *
 * A data class because sources destructure and copy it, as they do with the lib's class.
 */
data class MangasPage(val mangas: List<SManga>, val hasNextPage: Boolean)
