package eu.kanade.tachiyomi.extension.all.mangahappiness

import eu.kanade.tachiyomi.extension.all.mangahappiness.api.ReadingApiClient
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.ServerAddress
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.ServerCredentials
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.readingApi
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

const val TEST_KEY = "mhk_test-key-for-unit-tests-only-000000000000"

/** A local server under a deployment prefix and a client configured as the source configures its own. */
class TestServer(prefix: String = "/manga/") : AutoCloseable {
    val server = MockWebServer().apply { start() }
    val address: ServerAddress = ServerAddress.parse(server.url(prefix).toString())!!
    val credentials = ServerCredentials(address, TEST_KEY)
    val http: OkHttpClient = OkHttpClient.Builder()
        .readingApi { credentials }
        .build()
    val api = ReadingApiClient(http, address)

    fun json(body: String, code: Int = 200) {
        server.enqueue(
            MockResponse.Builder()
                .code(code)
                .addHeader("Content-Type", "application/json")
                .addHeader("Cache-Control", "no-store")
                .body(body)
                .build(),
        )
    }

    fun error(code: Int, apiCode: String) = json("""{"code":"$apiCode"}""", code)

    fun image(bytes: ByteArray = byteArrayOf(-1, -40, -1, -32)) {
        server.enqueue(
            MockResponse.Builder()
                .addHeader("Content-Type", "image/jpeg")
                .body(okio.Buffer().write(bytes))
                .build(),
        )
    }

    fun take(): RecordedRequest = server.takeRequest(5, TimeUnit.SECONDS) ?: error("No request reached the server")

    override fun close() {
        server.close()
    }
}

fun summary(id: String, title: String = "Work $id", nsfw: Boolean = false, cover: String? = "manga/$id/cover?v=1") = """{"id":"$id","title":"$title","url":"manga/$id","coverUrl":${cover?.let { "\"$it\"" } ?: "null"},"nsfw":$nsfw}"""

fun page(items: List<String>, page: Int = 1, hasNextPage: Boolean = false) = """{"items":[${items.joinToString(",")}],"page":$page,"size":50,"hasNextPage":$hasNextPage}"""
