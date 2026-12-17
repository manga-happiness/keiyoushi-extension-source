package eu.kanade.tachiyomi.extension.all.mangahappiness

import eu.kanade.tachiyomi.extension.all.mangahappiness.api.IMAGE_ACCEPT
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.ReadingApiException
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.acceptingImages
import kotlinx.coroutines.runBlocking
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ChapterReadingTest {

    private fun chapter(id: String, number: String?, uploadedAt: String? = "2026-12-01T10:00:00Z", downloadedAt: Long = 1765843200000) = """{"id":"$id","name":"Chapter $id","number":${number?.let { "\"$it\"" } ?: "null"},
        |"uploadedAt":${uploadedAt?.let { "\"$it\"" } ?: "null"},"downloadedAt":$downloadedAt,"pageCount":3,"pagesUrl":"chapters/$id/pages"}
    """.trimMargin()

    @Test
    fun `reading order reversed`() = TestServer().use { test ->
        test.json("""{"items":[${chapter("c1", "1")},${chapter("c2", "2")},${chapter("c25", "2.5")}]}""")
        val chapters = runBlocking { test.api.chapters("w") }.toSChapters()
        assertEquals("/manga/api/reading/v1/manga/w/chapters", test.take().url.encodedPath)
        assertEquals(listOf("c25", "c2", "c1"), chapters.map { it.url })
        assertEquals(listOf(2.5f, 2f, 1f), chapters.map { it.chapterNumber })
    }

    @Test
    fun `chapter removed from the server`() = TestServer().use { test ->
        test.json("""{"items":[${chapter("c1", "1")},${chapter("c2", "2")}]}""")
        test.json("""{"items":[${chapter("c1", "1")}]}""")
        runBlocking { test.api.chapters("w") }
        assertEquals(listOf("c1"), runBlocking { test.api.chapters("w") }.toSChapters().map { it.url })
    }

    @Test
    fun `work without downloaded chapters`() = TestServer().use { test ->
        test.json("""{"items":[]}""")
        assertTrue(runBlocking { test.api.chapters("w") }.toSChapters().isEmpty())
    }

    @Test
    fun `fractional number`() = TestServer().use { test ->
        test.json("""{"items":[${chapter("c", "12.5")}]}""")
        val chapter = runBlocking { test.api.chapters("w") }.toSChapters().single()
        assertEquals(12.5f, chapter.chapterNumber)
        assertEquals("Chapter c", chapter.name)
    }

    @Test
    fun `missing or unreadable number lets the app decide`() {
        assertEquals(-1f, parseChapter(chapter("a", null)).chapterNumber)
        assertEquals(-1f, parseChapter(chapter("b", "Extra")).chapterNumber)
    }

    @Test
    fun `upload date is read as an ISO-8601 instant`() {
        assertEquals(1796119200000, parseChapter(chapter("a", "1", uploadedAt = "2026-12-01T10:00:00Z")).dateUpload)
        assertEquals(1796119200000, parseChapter(chapter("b", "1", uploadedAt = "2026-12-01T07:00:00-03:00")).dateUpload)
    }

    @Test
    fun `imported chapter without upload date`() {
        assertEquals(1765843200000, parseChapter(chapter("a", "1", uploadedAt = null, downloadedAt = 1765843200000)).dateUpload)
        assertEquals(1765843200000, parseChapter(chapter("b", "1", uploadedAt = "yesterday", downloadedAt = 1765843200000)).dateUpload)
    }

    @Test
    fun `opening a chapter`() = TestServer().use { test ->
        val pages = (0 until 24).shuffled(kotlin.random.Random(7)).joinToString(",") { """{"id":"p$it","index":$it,"url":"chapters/c/pages/p$it","width":800,"height":1200,"contentType":"image/webp"}""" }
        test.json("""{"chapterId":"c","version":"v3","pages":[$pages]}""")
        val result = runBlocking { test.api.pages("c") }.toPages(test.api::resolve)
        assertEquals("/manga/api/reading/v1/chapters/c/pages", test.take().url.encodedPath)
        assertEquals(24, result.size)
        assertEquals((0 until 24).toList(), result.map { it.index })
        assertEquals((0 until 24).map { test.address.apiBase.resolve("chapters/c/pages/p$it").toString() }, result.map { it.imageUrl })
    }

    @Test
    fun `conversion rules changed while reading`() = TestServer().use { test ->
        test.error(410, "STALE_PAGE")
        val request = Request.Builder().url(test.api.resolve("chapters/c/pages/p1")).build()
        val failure = assertThrows(ReadingApiException::class.java) { test.http.newCall(request).execute() }
        assertEquals("The pages of this chapter changed on the server. Reopen the chapter.", failure.message)
    }

    @Test
    fun `page images are requested as images, with the key`() = TestServer().use { test ->
        test.image(byteArrayOf(1, 2, 3, 4))
        val request = Request.Builder().url(test.api.resolve("chapters/c/pages/p1")).build().acceptingImages()
        val bytes = test.http.newCall(request).execute().use { it.body.bytes() }
        val recorded = test.take()
        assertEquals(IMAGE_ACCEPT, recorded.headers["Accept"])
        assertTrue(recorded.headers["Accept"]!!.contains("image/avif"))
        assertEquals(TEST_KEY, recorded.headers["X-API-Key"])
        assertEquals(listOf<Byte>(1, 2, 3, 4), bytes.toList())
    }

    @Test
    fun `chapter read to the end sends only GET requests under the API`() = TestServer().use { test ->
        test.json(page(listOf(summary("w"))))
        test.json("""{"id":"w","title":"W","description":null,"genres":[],"status":"ongoing","coverUrl":"manga/w/cover","chaptersUrl":"manga/w/chapters","nsfw":false}""")
        test.json("""{"items":[${chapter("c", "1")}]}""")
        test.json("""{"chapterId":"c","version":"v1","pages":[{"id":"p0","index":0,"url":"chapters/c/pages/p0","width":1,"height":1,"contentType":"image/jpeg"},{"id":"p1","index":1,"url":"chapters/c/pages/p1","width":1,"height":1,"contentType":"image/jpeg"}]}""")
        test.image()
        test.image()
        test.image()
        val pages = runBlocking {
            val works = test.api.works(1, "").toMangasPage(test.api::resolve, hideNsfw = true)
            val work = test.api.work(works.mangas.single().url).toSManga(test.api::resolve)
            val chapter = test.api.chapters(work.url).toSChapters().single()
            listOf(work.thumbnailUrl!!) + test.api.pages(chapter.url).toPages(test.api::resolve).map { it.imageUrl!! }
        }
        pages.forEach { test.http.newCall(Request.Builder().url(it).build()).execute().close() }
        val requests = List(test.server.requestCount) { test.take() }
        assertEquals(7, requests.size)
        requests.forEach { request ->
            assertEquals("GET", request.method)
            assertTrue(request.url.encodedPath, request.url.encodedPath.startsWith("/manga/api/reading/v1/"))
        }
    }

    private fun parseChapter(json: String) = eu.kanade.tachiyomi.extension.all.mangahappiness.api.ReadingApiClient.json
        .decodeFromString(eu.kanade.tachiyomi.extension.all.mangahappiness.api.ChapterDto.serializer(), json)
        .toSChapter()
}
