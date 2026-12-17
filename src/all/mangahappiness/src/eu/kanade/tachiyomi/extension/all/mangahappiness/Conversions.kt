package eu.kanade.tachiyomi.extension.all.mangahappiness

import eu.kanade.tachiyomi.extension.all.mangahappiness.api.ChapterDto
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.MangaDto
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.MangaPageDto
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.MangaSummaryDto
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.PageDto
import keiyoushi.source.model.MangasPage
import keiyoushi.source.model.Page
import keiyoushi.source.model.SChapter
import keiyoushi.source.model.SManga
import okhttp3.HttpUrl
import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

// From the reading API models to the app's. Stored references are the API's opaque IDs only.

/**
 * A page of the library as the app shows it. With [hideNsfw], NSFW works leave only this page; the next page
 * still follows the server's `hasNextPage`.
 */
internal fun MangaPageDto.toMangasPage(resolve: (String) -> HttpUrl, hideNsfw: Boolean): MangasPage = MangasPage(
    mangas = items.filterNot { hideNsfw && it.nsfw }.map { it.toSManga(resolve) },
    hasNextPage = hasNextPage,
)

internal fun MangaSummaryDto.toSManga(resolve: (String) -> HttpUrl): SManga = SManga(
    url = id,
    title = title,
    thumbnailUrl = coverUrl?.let { resolve(it).toString() },
)

internal fun MangaDto.toSManga(resolve: (String) -> HttpUrl): SManga = SManga(
    url = id,
    title = title,
    thumbnailUrl = coverUrl?.let { resolve(it).toString() },
    description = description,
    genres = genres,
    status = workStatus(status),
    initialized = true,
)

internal fun workStatus(status: String?): SManga.Status = when (status) {
    "ongoing" -> SManga.Status.ONGOING
    "completed" -> SManga.Status.COMPLETED
    "hiatus" -> SManga.Status.ON_HIATUS
    "cancelled" -> SManga.Status.CANCELLED
    else -> SManga.Status.UNKNOWN
}

/** The chapters newest first, as the app expects them: the reverse of the API's reading order, never re-sorted. */
internal fun List<ChapterDto>.toSChapters(): List<SChapter> = asReversed().map { it.toSChapter() }

internal fun ChapterDto.toSChapter(): SChapter = SChapter(
    url = id,
    name = name,
    chapterNumber = number?.trim()?.toFloatOrNull() ?: -1f,
    dateUpload = uploadedAt?.let(::parseInstant) ?: downloadedAt,
)

/** An ISO-8601 instant in milliseconds since the epoch, or null when [text] is not one. */
internal fun parseInstant(text: String): Long? = try {
    Instant.parse(text).toEpochMilli()
} catch (_: DateTimeParseException) {
    try {
        OffsetDateTime.parse(text).toInstant().toEpochMilli()
    } catch (_: DateTimeParseException) {
        null
    }
}

/** The pages in `index` order, each with its resolved image URL. */
internal fun List<PageDto>.toPages(resolve: (String) -> HttpUrl): List<Page> = sortedBy { it.index }
    .mapIndexed { position, page -> Page(index = position, imageUrl = resolve(page.url).toString()) }
