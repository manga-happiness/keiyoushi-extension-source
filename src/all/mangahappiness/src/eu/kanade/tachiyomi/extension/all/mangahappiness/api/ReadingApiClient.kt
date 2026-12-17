package eu.kanade.tachiyomi.extension.all.mangahappiness.api

import keiyoushi.network.call
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/**
 * The reading API v1 routes the client calls, as the OpenAPI contract writes them under the API base. Each
 * `{parameter}` takes one opaque ID, encoded as a single path segment.
 */
enum class Route(val template: String) {
    WORKS("manga"),
    WORK("manga/{mangaId}"),
    CHAPTERS("manga/{mangaId}/chapters"),
    PAGES("chapters/{chapterId}/pages"),
    ;

    fun url(base: HttpUrl, vararg ids: String): HttpUrl {
        val builder = base.newBuilder()
        var next = 0
        for (segment in template.split('/')) {
            if (segment.startsWith('{')) {
                builder.addPathSegment(ids[next++])
            } else {
                builder.addPathSegment(segment)
            }
        }
        require(next == ids.size) { "$this takes $next IDs, got ${ids.size}" }
        return builder.build()
    }
}

/**
 * Client of a server's reading API v1. It only sends `GET` requests under the API base, through a client
 * configured with [readingApi], so it never records progress, admits downloads or reads online.
 */
class ReadingApiClient(
    private val client: OkHttpClient,
    val address: ServerAddress,
) {

    /**
     * One page of the library works that have a chapter downloaded on the server: every such work when [query] is
     * blank, else those whose title contains it. A server from before the `downloaded` filter ignores it and lists
     * every work.
     */
    suspend fun works(page: Int, query: String): MangaPageDto {
        val text = query.trim()
        if (text.length > MAX_QUERY_LENGTH) throw ReadingApiException(ReadingApiException.QUERY_TOO_LONG)
        val url = Route.WORKS.url(address.apiBase).newBuilder()
            .apply { if (text.isNotEmpty()) addQueryParameter("q", text) }
            // Works without a downloaded chapter would open to an empty chapter list
            .addQueryParameter("downloaded", "true")
            .addQueryParameter("page", page.toString())
            .addQueryParameter("size", PAGE_SIZE.toString())
            .build()
        return get(url, MangaPageDto.serializer())
    }

    suspend fun work(id: String): MangaDto = get(Route.WORK.url(address.apiBase, id), MangaDto.serializer())

    /** The downloaded chapters of a work, first chapter first, as the API lists them. */
    suspend fun chapters(workId: String): List<ChapterDto> = get(Route.CHAPTERS.url(address.apiBase, workId), ChapterListDto.serializer()).items

    suspend fun pages(chapterId: String): List<PageDto> = get(Route.PAGES.url(address.apiBase, chapterId), PageListDto.serializer()).pages

    /** Resolves a relative link the API returned, such as a cover or page URL, against the API base. */
    fun resolve(link: String): HttpUrl = address.apiBase.resolve(link)
        ?: throw ReadingApiException("The server returned an invalid link.")

    private suspend fun <T> get(url: HttpUrl, deserializer: DeserializationStrategy<T>): T {
        val request = Request.Builder().url(url).header("Accept", "application/json").build()
        // Error responses already failed in ApiErrorInterceptor; any other one still fails here, never as an empty result
        val response = try {
            client.call(request)
        } catch (failure: IOException) {
            // OkHttp and the call helper wrap failures to keep the caller's stack; hand back the API's own failure
            throw generateSequence<Throwable>(failure) { it.cause }.filterIsInstance<ReadingApiException>().firstOrNull() ?: failure
        }
        return response.use { json.decodeFromString(deserializer, it.body.string()) }
    }

    companion object {
        const val PAGE_SIZE = 50

        val json = Json { ignoreUnknownKeys = true }
    }
}
