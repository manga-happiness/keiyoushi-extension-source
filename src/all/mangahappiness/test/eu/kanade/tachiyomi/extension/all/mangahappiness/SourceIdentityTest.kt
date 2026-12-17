package eu.kanade.tachiyomi.extension.all.mangahappiness

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

/** The source ID and package never change: the app's library, downloads and backups depend on them. */
class SourceIdentityTest {

    private val buildFile = File("build.gradle.kts").readText()

    private fun declared(key: String): String = Regex("""\b$key = "?([^"\n]+?)"?L?\n""").findAll(buildFile).last().groupValues[1]

    @Test
    fun `build check`() {
        val name = declared("name")
        val lang = declared("lang")
        assertEquals("Manga Happiness", name)
        assertEquals("all", lang)
        assertTrue("versionId stays 1", !buildFile.contains("versionId"))
        assertEquals(1883543231580039803L, mihonSourceId(name, lang, 1))
        assertEquals(mihonSourceId(name, lang, 1), declared("id").toLong())
    }

    @Test
    fun `references are opaque IDs`() {
        assertEquals("1883543231580039803", mihonSourceId("Manga Happiness", "all", 1).toString())
        assertEquals(PREF_API_KEY, "__PRIVATE_api_key")
    }

    @Test
    fun `the package comes from the module folder`() {
        val folder = File("").absoluteFile
        assertEquals("mangahappiness", folder.name)
        assertEquals("all", folder.parentFile.name)
    }

    /** Mihon's source ID: the first 8 MD5 bytes of `name/lang/versionId`, lowercase, big-endian, sign bit cleared. */
    private fun mihonSourceId(name: String, lang: String, versionId: Int): Long {
        val bytes = MessageDigest.getInstance("MD5").digest("${name.lowercase()}/$lang/$versionId".toByteArray())
        return (0..7).map { bytes[it].toLong() and 0xff }.reduce { acc, value -> (acc shl 8) or value } and Long.MAX_VALUE
    }
}
