package eu.kanade.tachiyomi.extension.all.mangahappiness.api

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * The address of a Manga Happiness server as the user set it, with any deployment prefix, and the base of its
 * reading API v1.
 *
 * @property root the server address, always ending in `/`.
 */
class ServerAddress private constructor(val root: HttpUrl) {

    /** The base every API request and every link the API returns resolve against, ending in `/api/reading/v1/`. */
    val apiBase: HttpUrl = root.resolve(API_PATH)!!

    /** Whether [url] goes to this server: same scheme, host and port. Only those requests carry the API key. */
    fun isSameOrigin(url: HttpUrl): Boolean = url.scheme == root.scheme && url.host == root.host && url.port == root.port

    override fun equals(other: Any?): Boolean = other is ServerAddress && other.root == root

    override fun hashCode(): Int = root.hashCode()

    override fun toString(): String = root.toString()

    companion object {
        private const val API_PATH = "api/reading/v1/"

        /**
         * Reads [text] as a server address: an `http` or `https` URL, with or without a deployment prefix, without
         * credentials, query or fragment. Surrounding spaces and a final slash are ignored.
         *
         * @return the address, or null when [text] is not one.
         */
        fun parse(text: String): ServerAddress? {
            val trimmed = text.trim()
            if (!trimmed.startsWith("http://", ignoreCase = true) && !trimmed.startsWith("https://", ignoreCase = true)) {
                return null
            }
            val url = trimmed.toHttpUrlOrNull() ?: return null
            if (url.username.isNotEmpty() || url.password.isNotEmpty() || url.query != null || url.fragment != null) {
                return null
            }
            val prefix = url.encodedPathSegments.filter { it.isNotEmpty() }
            val root = url.newBuilder()
                .encodedPath("/" + prefix.joinToString("") { "$it/" })
                .build()
            return ServerAddress(root)
        }
    }
}
