package eu.kanade.tachiyomi.extension.all.mangahappiness

import android.text.InputType
import android.widget.Toast
import androidx.preference.EditTextPreference
import androidx.preference.PreferenceScreen
import androidx.preference.SwitchPreferenceCompat
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.ReadingApiClient
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.ReadingApiException
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.ServerAddress
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.ServerCredentials
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.acceptingImages
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.readingApi
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.model.FilterList
import keiyoushi.annotation.Source
import keiyoushi.source.KeiSource
import keiyoushi.source.model.MangasPage
import keiyoushi.source.model.Page
import keiyoushi.source.model.SChapter
import keiyoushi.source.model.SManga
import keiyoushi.source.model.SMangaUpdate
import keiyoushi.utils.getPreferencesLazy
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Reads the personal library of a Manga Happiness server through its reading API v1: the works of the API key's
 * owner and their chapters downloaded on the server. It only reads; it never records progress or admits downloads.
 */
@Source
class MangaHappiness(
    override val lang: String,
    override val id: Long,
) : KeiSource(),
    ConfigurableSource {

    override val name = "Manga Happiness"

    // The reading API has no "recently updated" order
    override val supportsLatest = false

    private val preferences by getPreferencesLazy()

    private val settings get() = SourceSettings(
        address = preferences.getString(PREF_ADDRESS, "")!!,
        apiKey = preferences.getString(PREF_API_KEY, "")!!,
        hideNsfw = preferences.getBoolean(PREF_HIDE_NSFW, true),
    )

    /** The configured server address, or an empty text while it is not set. */
    override val baseUrl: String get() = settings.address()?.root?.toString()?.removeSuffix("/").orEmpty()

    override fun OkHttpClient.Builder.configureClient(): OkHttpClient.Builder = readingApi { settings.credentials() }

    private fun api(): ReadingApiClient = settings.credentials()
        ?.let { ReadingApiClient(client, it.address) }
        ?: throw ReadingApiException.configurationMissing()

    override suspend fun getPopularMangaList(page: Int): MangasPage = browse(page, query = "")

    override suspend fun getLatestMangaList(page: Int): MangasPage = throw UnsupportedOperationException("The reading API has no latest list")

    override suspend fun getSearchMangaList(page: Int, query: String, filters: FilterList): MangasPage = browse(page, query)

    private suspend fun browse(page: Int, query: String): MangasPage {
        val api = api()
        return api.works(page, query).toMangasPage(api::resolve, settings.hideNsfw)
    }

    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate = SMangaUpdate(
        manga = {
            if (fetchDetails) {
                val api = api()
                api.work(manga.url).toSManga(api::resolve)
            } else {
                manga
            }
        },
        chapters = { if (fetchChapters) api().chapters(manga.url).toSChapters() else chapters },
    )

    // The API has no web address for a work, and API URLs need the key: open the server's web application instead
    override fun getMangaUrl(manga: SManga): String = settings.address()?.root?.toString() ?: throw ReadingApiException.configurationMissing()

    override fun getChapterUrl(chapter: SChapter): String = settings.address()?.root?.toString() ?: throw ReadingApiException.configurationMissing()

    override suspend fun getPageList(chapter: SChapter): List<Page> {
        val api = api()
        return api.pages(chapter.url).toPages(api::resolve)
    }

    override fun getImageRequest(page: Page): Request = super.getImageRequest(page).acceptingImages()

    override fun setupPreferenceScreen(screen: PreferenceScreen) {
        val address = EditTextPreference(screen.context).apply {
            key = PREF_ADDRESS
            title = "Server address"
            dialogMessage = "The address of your Manga Happiness server, with its path prefix if it has one, such as https://example.com/manga"
            summary = settings.address()?.toString() ?: "Not set"
            setDefaultValue("")
            setOnBindEditTextListener { it.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI }
            setOnPreferenceChangeListener { preference, value ->
                val parsed = ServerAddress.parse(value as String)
                if (parsed == null) {
                    Toast.makeText(screen.context, "Enter an http or https address", Toast.LENGTH_LONG).show()
                    false
                } else {
                    preference.summary = parsed.toString()
                    true
                }
            }
        }

        val apiKey = EditTextPreference(screen.context).apply {
            key = PREF_API_KEY
            title = "API key"
            dialogMessage = "A reading API key created in Preferences > API keys on the server"
            summary = apiKeySummary(settings.apiKey)
            setDefaultValue("")
            setOnBindEditTextListener { it.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
            setOnPreferenceChangeListener { preference, value ->
                preference.summary = apiKeySummary(value as String)
                true
            }
        }

        val hideNsfw = SwitchPreferenceCompat(screen.context).apply {
            key = PREF_HIDE_NSFW
            title = "Hide NSFW works"
            summary = "Leave NSFW works out of the library list and the search results"
            setDefaultValue(true)
        }

        screen.addPreference(address)
        screen.addPreference(apiKey)
        screen.addPreference(hideNsfw)
    }

    private fun apiKeySummary(value: String) = if (value.isBlank()) "Not set" else "Saved"
}

/** The source settings as the user saved them. */
internal class SourceSettings(
    private val address: String,
    val apiKey: String,
    val hideNsfw: Boolean,
) {
    fun address(): ServerAddress? = ServerAddress.parse(address)

    /** The server and key, or null while either is not set: then every operation fails before any request. */
    fun credentials(): ServerCredentials? {
        val server = address() ?: return null
        val key = apiKey.trim().takeIf { it.isNotEmpty() } ?: return null
        return ServerCredentials(server, key)
    }
}

internal const val PREF_ADDRESS = "server_address"

// Private keys stay out of the app's backups unless the user includes private preferences
internal const val PREF_API_KEY = "__PRIVATE_api_key"

internal const val PREF_HIDE_NSFW = "hide_nsfw"
