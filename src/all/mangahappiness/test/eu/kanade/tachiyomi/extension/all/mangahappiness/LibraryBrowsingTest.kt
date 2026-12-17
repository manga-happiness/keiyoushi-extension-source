package eu.kanade.tachiyomi.extension.all.mangahappiness

import eu.kanade.tachiyomi.extension.all.mangahappiness.api.ReadingApiException
import keiyoushi.source.model.SManga
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryBrowsingTest {

    @Test
    fun `second page`() = TestServer().use { test ->
        test.json(page(listOf(summary("b"), summary("a")), page = 2, hasNextPage = true))
        val result = runBlocking { test.api.works(2, "") }.toMangasPage(test.api::resolve, hideNsfw = true)
        val request = test.take()
        assertEquals("/manga/api/reading/v1/manga", request.url.encodedPath)
        assertEquals("downloaded=true&page=2&size=50", request.url.encodedQuery)
        assertEquals(listOf("b", "a"), result.mangas.map { it.url })
        assertEquals(listOf("Work b", "Work a"), result.mangas.map { it.title })
        assertTrue(result.hasNextPage)
    }

    @Test
    fun `search by title`() = TestServer().use { test ->
        test.json(page(listOf(summary("op", "One Piece"))))
        runBlocking { test.api.works(1, "  one piece ") }
        assertEquals("q=one%20piece&downloaded=true&page=1&size=50", test.take().url.encodedQuery)
    }

    @Test
    fun `blank search lists everything`() = TestServer().use { test ->
        test.json(page(emptyList()))
        runBlocking { test.api.works(1, "   ") }
        assertNull(test.take().url.queryParameter("q"))
    }

    @Test
    fun `text too long`() = TestServer().use { test ->
        val failure = assertThrows(ReadingApiException::class.java) { runBlocking { test.api.works(1, "x".repeat(201)) } }
        assertEquals("The search text is longer than 200 characters.", failure.message)
        assertEquals(0, test.server.requestCount)
    }

    @Test
    fun `summary cover resolves against the API base`() = TestServer().use { test ->
        test.json(page(listOf(summary("a"), summary("b", cover = null))))
        val mangas = runBlocking { test.api.works(1, "") }.toMangasPage(test.api::resolve, hideNsfw = true).mangas
        assertEquals(test.address.apiBase.resolve("manga/a/cover?v=1").toString(), mangas[0].thumbnailUrl)
        assertNull(mangas[1].thumbnailUrl)
    }

    @Test
    fun `work in hiatus`() = TestServer().use { test ->
        test.json(
            """{"id":"w","title":"Work","description":"About it","genres":["Action","Drama"],"status":"hiatus",
            |"coverUrl":"manga/w/cover?v=2","chaptersUrl":"manga/w/chapters","nsfw":false}
            """.trimMargin(),
        )
        val manga = runBlocking { test.api.work("w") }.toSManga(test.api::resolve)
        assertEquals("/manga/api/reading/v1/manga/w", test.take().url.encodedPath)
        assertEquals(SManga.Status.ON_HIATUS, manga.status)
        assertEquals("w", manga.url)
        assertEquals("About it", manga.description)
        assertEquals(listOf("Action", "Drama"), manga.genres)
        assertEquals(test.address.apiBase.resolve("manga/w/cover?v=2").toString(), manga.thumbnailUrl)
        assertTrue(manga.initialized)
    }

    @Test
    fun `every status maps to the app's`() {
        val expected = mapOf(
            "ongoing" to SManga.Status.ONGOING,
            "completed" to SManga.Status.COMPLETED,
            "hiatus" to SManga.Status.ON_HIATUS,
            "cancelled" to SManga.Status.CANCELLED,
            "unknown" to SManga.Status.UNKNOWN,
            null to SManga.Status.UNKNOWN,
        )
        expected.forEach { (status, mapped) -> assertEquals(mapped, workStatus(status)) }
    }

    @Test
    fun `work without a stored cover`() = TestServer().use { test ->
        test.json("""{"id":"w","title":"Work","description":null,"genres":[],"status":null,"coverUrl":null,"chaptersUrl":"manga/w/chapters","nsfw":false}""")
        val manga = runBlocking { test.api.work("w") }.toSManga(test.api::resolve)
        assertNull(manga.thumbnailUrl)
        assertEquals(1, test.server.requestCount)
    }

    @Test
    fun `page with NSFW works`() = TestServer().use { test ->
        val items = (1..20).map { summary("w$it", nsfw = it in setOf(3, 9, 17)) }
        test.json(page(items, hasNextPage = true))
        val result = runBlocking { test.api.works(1, "") }.toMangasPage(test.api::resolve, hideNsfw = true)
        assertEquals(17, result.mangas.size)
        assertTrue(result.mangas.none { it.url in setOf("w3", "w9", "w17") })
        assertTrue(result.hasNextPage)
        assertEquals(1, test.server.requestCount)
    }

    @Test
    fun `preference turned off`() = TestServer().use { test ->
        test.json(page(listOf(summary("safe"), summary("adult", nsfw = true))))
        val result = runBlocking { test.api.works(1, "") }.toMangasPage(test.api::resolve, hideNsfw = false)
        assertEquals(listOf("safe", "adult"), result.mangas.map { it.url })
    }
}
