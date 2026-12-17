package eu.kanade.tachiyomi.extension.all.mangahappiness.api

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Dns
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

/** The server and the key requests to it carry. */
class ServerCredentials(val address: ServerAddress, val apiKey: String)

private const val API_KEY_HEADER = "X-API-Key"

/**
 * Configures a client for the reading API: the key goes in `X-API-Key` only to the configured server, error
 * responses of that server become [ReadingApiException]s, and names resolve through the system DNS, because DNS
 * over HTTPS does not resolve local network names and addresses.
 *
 * @param credentials returns the current server and key, or null while they are not set.
 */
fun OkHttpClient.Builder.readingApi(credentials: () -> ServerCredentials?): OkHttpClient.Builder = apply {
    dns(Dns.SYSTEM)
    addInterceptor(ApiErrorInterceptor(credentials))
    addNetworkInterceptor(ApiKeyInterceptor(credentials))
}

/**
 * Adds the key to each request that goes to the configured server, and to no other. As a network interceptor it
 * runs for every redirect hop, so a redirect to another origin never carries the key. It never sends
 * `Authorization`.
 */
internal class ApiKeyInterceptor(private val credentials: () -> ServerCredentials?) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val current = credentials()
        val builder = request.newBuilder()
            .removeHeader(API_KEY_HEADER)
            .removeHeader("Authorization")
        if (current != null && current.address.isSameOrigin(request.url)) {
            builder.header(API_KEY_HEADER, current.apiKey)
        }
        return chain.proceed(builder.build())
    }
}

/**
 * Turns each error response of the configured server into a [ReadingApiException] with the message of its API
 * `code`, also for the covers and page images the app requests itself.
 */
internal class ApiErrorInterceptor(private val credentials: () -> ServerCredentials?) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        val current = credentials() ?: return response
        if (response.isSuccessful || !current.address.isSameOrigin(response.request.url)) {
            return response
        }
        val code = response.use { errorCode(it) }
        val url = response.request.url
        val request = "${response.request.method} ${url.encodedPath}${url.encodedQuery?.let { "?$it" } ?: ""}"
        throw ReadingApiException.of(response.code, code, request)
    }

    private fun errorCode(response: Response): String? = runCatching {
        errorJson.parseToJsonElement(response.body.string()).jsonObject["code"]?.jsonPrimitive?.content
    }.getOrNull()

    private companion object {
        val errorJson = Json { ignoreUnknownKeys = true }
    }
}

/** The image types the server may serve a page in, after its conversion rules. */
internal const val IMAGE_ACCEPT = "image/avif,image/webp,image/png,image/jpeg,image/gif,image/*;q=0.8"

/** A page image request that accepts every format the reading API serves. */
fun Request.acceptingImages(): Request = newBuilder().header("Accept", IMAGE_ACCEPT).build()
