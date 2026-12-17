package eu.kanade.tachiyomi.extension.all.mangahappiness.api

import kotlinx.serialization.Serializable

// The reading API v1 schemas, with only the fields the source reads. Unknown fields are ignored, so the API can
// keep growing by additions.

/** `MangaPage`: one page of the library. */
@Serializable
class MangaPageDto(
    val items: List<MangaSummaryDto>,
    val hasNextPage: Boolean,
)

/** `MangaSummary`: a work as the library lists it. */
@Serializable
class MangaSummaryDto(
    val id: String,
    val title: String,
    val coverUrl: String? = null,
    val nsfw: Boolean,
)

/** `Manga`: the details of a work. */
@Serializable
class MangaDto(
    val id: String,
    val title: String,
    val description: String? = null,
    val genres: List<String>,
    val status: String? = null,
    val coverUrl: String? = null,
)

/** `ChapterList`: the downloaded chapters of a work, first chapter first. */
@Serializable
class ChapterListDto(
    val items: List<ChapterDto>,
)

/** `Chapter`: a chapter with verified downloaded files. */
@Serializable
class ChapterDto(
    val id: String,
    val name: String,
    val number: String? = null,
    val uploadedAt: String? = null,
    val downloadedAt: Long,
)

/** `PageList`: the pages of one content version of a chapter. */
@Serializable
class PageListDto(
    val pages: List<PageDto>,
)

/** `Page`: one page image. */
@Serializable
class PageDto(
    val index: Int,
    val url: String,
)
