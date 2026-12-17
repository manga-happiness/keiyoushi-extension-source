package eu.kanade.tachiyomi.extension.all.mangahappiness

import eu.kanade.tachiyomi.extension.all.mangahappiness.api.ReadingApiException
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.Route
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.ServerAddress
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ServerConnectionTest {

    @Test
    fun `address with a deployment prefix`() {
        val address = ServerAddress.parse("https://example.test/manga/")!!
        assertEquals("https://example.test/manga/api/reading/v1/", address.apiBase.toString())
        assertEquals(address, ServerAddress.parse("  https://example.test/manga  "))
    }

    @Test
    fun `address without a prefix`() {
        assertEquals("http://192.168.0.10:8080/api/reading/v1/", ServerAddress.parse("http://192.168.0.10:8080")!!.apiBase.toString())
    }

    @Test
    fun `invalid address`() {
        listOf("ftp://example.test", "example.test", "not a url", "", "https://user:secret@example.test", "https://example.test/?a=1", "https://example.test/#top")
            .forEach { assertNull(it, ServerAddress.parse(it)) }
    }

    @Test
    fun `missing key`() {
        assertNull(SourceSettings(address = "https://example.test", apiKey = "  ", hideNsfw = true).credentials())
        assertNull(SourceSettings(address = "", apiKey = TEST_KEY, hideNsfw = true).credentials())
        assertEquals("Set the server address and the API key in the source settings.", ReadingApiException.configurationMissing().message)
    }

    @Test
    fun `every request carries the key only in the header`() = TestServer().use { test ->
        test.json(page(listOf(summary("a"))))
        test.json("""{"id":"a","title":"A","description":null,"genres":[],"status":null,"coverUrl":null,"chaptersUrl":"manga/a/chapters","nsfw":false}""")
        test.json("""{"items":[]}""")
        test.json("""{"chapterId":"c","version":"v1","pages":[]}""")
        test.image()
        test.image()
        runBlocking {
            test.api.works(1, "")
            test.api.work("a")
            test.api.chapters("a")
            test.api.pages("c")
        }
        // The app loads covers and page images with the source's client
        listOf("manga/a/cover?v=1", "chapters/c/pages/p1").forEach { link ->
            test.http.newCall(Request.Builder().url(test.api.resolve(link)).header("Authorization", "Basic leak").build()).execute().close()
        }
        repeat(6) {
            val request = test.take()
            assertEquals(TEST_KEY, request.headers["X-API-Key"])
            assertNull(request.headers["Authorization"])
            assertFalse(request.url.toString().contains(TEST_KEY))
            assertEquals("GET", request.method)
        }
    }

    @Test
    fun `redirect to another origin`() = TestServer().use { test ->
        MockWebServer().apply { start() }.use { other ->
            other.enqueue(MockResponse.Builder().body("{}").build())
            test.server.enqueue(MockResponse.Builder().code(302).addHeader("Location", other.url("/elsewhere").toString()).build())
            test.http.newCall(Request.Builder().url(test.api.resolve("manga/a/cover")).build()).execute().close()
            assertEquals(TEST_KEY, test.take().headers["X-API-Key"])
            val redirected = other.takeRequest()
            assertEquals("/elsewhere", redirected.url.encodedPath)
            assertNull(redirected.headers["X-API-Key"])
        }
    }

    @Test
    fun `cover link under a prefix`() {
        val address = ServerAddress.parse("https://example.test/manga")!!
        assertEquals("https://example.test/manga/api/reading/v1/manga/abc/cover?v=3", address.apiBase.resolve("manga/abc/cover?v=3").toString())
    }

    @Test
    fun `ID with reserved characters`() {
        val base = ServerAddress.parse("https://example.test")!!.apiBase
        val url = Route.CHAPTERS.url(base, "a/b?c")
        assertEquals("/api/reading/v1/manga/a%2Fb%3Fc/chapters", url.encodedPath)
        assertEquals(listOf("api", "reading", "v1", "manga", "a/b?c", "chapters"), url.pathSegments)
    }

    @Test
    fun `revoked key`() = TestServer().use { test ->
        test.error(401, "UNAUTHENTICATED")
        val failure = assertThrows(ReadingApiException::class.java) { runBlocking { test.api.works(1, "") } }
        assertEquals("The server refused the API key. Check the API key in the source settings.", failure.message)
        assertEquals(401, failure.status)
    }

    @Test
    fun `each error code has its own message`() = TestServer().use { test ->
        val expected = mapOf(
            "MANGA_NOT_FOUND" to "This work is no longer in your library on the server.",
            "CHAPTER_NOT_FOUND" to "This chapter is no longer downloaded on the server.",
        )
        for ((code, message) in expected) {
            test.error(404, code)
            val failure = assertThrows(ReadingApiException::class.java) { runBlocking { test.api.chapters("gone") } }
            assertEquals(message, failure.message)
        }
        test.error(400, "INVALID_REQUEST")
        val invalid = assertThrows(ReadingApiException::class.java) { runBlocking { test.api.works(3, "x") } }
        assertEquals("The server refused the request GET /manga/api/reading/v1/manga?q=x&downloaded=true&page=3&size=50.", invalid.message)
    }

    @Test
    fun `response without a recognizable body fails with its status`() = TestServer().use { test ->
        test.server.enqueue(MockResponse.Builder().code(502).body("<html>Bad gateway</html>").build())
        val failure = assertThrows(ReadingApiException::class.java) { runBlocking { test.api.works(1, "") } }
        assertEquals("The server answered with HTTP 502.", failure.message)
    }

    @Test
    fun `server unreachable`() {
        val closed = TestServer()
        closed.close()
        val failure = assertThrows(IOException::class.java) { runBlocking { closed.api.works(1, "") } }
        assertFalse(failure is ReadingApiException)
        assertTrue(failure.message.orEmpty().isNotEmpty())
    }
}
