package eu.kanade.tachiyomi.extension.all.mangahappiness.api

import java.io.IOException

/**
 * A failure of the reading API, with a message for the user. It is an [IOException] so it can leave OkHttp
 * interceptors and reach the app as the message of a failed request.
 *
 * @property status the HTTP status, or null when no response was involved.
 * @property code the API error `code`, or null when the response had none.
 */
class ReadingApiException(
    message: String,
    val status: Int? = null,
    val code: String? = null,
) : IOException(message) {

    companion object {
        const val CONFIGURATION_MISSING = "Set the server address and the API key in the source settings."
        const val QUERY_TOO_LONG = "The search text is longer than $MAX_QUERY_LENGTH characters."

        /** The failure for an error response of the API, by its [code] when the body had one. */
        fun of(status: Int, code: String?, request: String): ReadingApiException {
            val message = when (code) {
                "UNAUTHENTICATED" -> "The server refused the API key. Check the API key in the source settings."
                "MANGA_NOT_FOUND" -> "This work is no longer in your library on the server."
                "CHAPTER_NOT_FOUND" -> "This chapter is no longer downloaded on the server."
                "PAGE_NOT_FOUND" -> "This page is no longer on the server. Reopen the chapter."
                "STALE_PAGE" -> "The pages of this chapter changed on the server. Reopen the chapter."
                "COVER_NOT_FOUND" -> "The server has no cover for this work."
                "INVALID_REQUEST" -> "The server refused the request $request."
                else -> "The server answered with HTTP $status."
            }
            return ReadingApiException(message, status, code)
        }

        fun configurationMissing() = ReadingApiException(CONFIGURATION_MISSING)
    }
}

/** The longest search text the reading API accepts. */
const val MAX_QUERY_LENGTH = 200
