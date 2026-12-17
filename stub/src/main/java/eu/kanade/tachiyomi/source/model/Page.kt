// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, stub/src/main/java/eu/kanade/tachiyomi/source/model/Page.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
package eu.kanade.tachiyomi.source.model

import android.net.Uri

@Suppress("Unused")
class Page(
    val url: String = "",
    var imageUrl: String? = null,
    /**
     * Key of the music playing on this page, not a url that expires. Consecutive pages with the same key are one
     * track, `null` is silence.
     *
     * @see SChapter.hasMusic
     * @since tachiyomix 1.7
     */
    var musicKey: String? = null,
) {
    @Deprecated("Not used by the app")
    val index: Int = throw Exception("Stub!")

    @Deprecated("Not used by sources")
    var uri: Uri? = null

    @Suppress("DEPRECATION")
    @Deprecated("The app doesn't utilize the index and uri fields", ReplaceWith("Page(url, imageUrl)"))
    constructor(
        index: Int,
        url: String = "",
        imageUrl: String? = null,
        uri: Uri? = null,
    ) : this(url, imageUrl) {
        this.uri = uri
    }
}
