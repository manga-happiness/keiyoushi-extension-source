package eu.kanade.tachiyomi.extension.all.mangahappiness

import eu.kanade.tachiyomi.extension.all.mangahappiness.api.ChapterDto
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.ChapterListDto
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.MangaDto
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.MangaPageDto
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.MangaSummaryDto
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.PageDto
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.PageListDto
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.ReadingApiClient
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.ReadingApiException
import eu.kanade.tachiyomi.extension.all.mangahappiness.api.Route
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Checks the client against a copy of the reading API v1 contract, taken from the Manga Happiness repository at
 * commit 99620b6fa06d3748bd20c16eaa378857eea0fd7a (backend/server/src/main/resources/reading-api/v1/openapi.json).
 * Refresh the copy when the API grows, and keep this commit in step.
 */
class ReadingApiContractTest {

    private val openApi: JsonObject = Json.parseToJsonElement(
        javaClass.classLoader!!.getResource("reading-api-v1/openapi.json")!!.readText(),
    ).jsonObject

    @Test
    fun `the client matches the contract`() {
        assertEquals(emptyList<String>(), contractProblems(openApi))
    }

    @Test
    fun `a field the client reads that leaves the contract is caught`() {
        val summary = openApi.at("components", "schemas", "MangaSummary")
        val withoutTitle = JsonObject(summary.toMutableMap().apply { put("properties", JsonObject(summary.at("properties") - "title")) })
        val schemas = JsonObject(openApi.at("components", "schemas") + ("MangaSummary" to withoutTitle))
        val mutated = JsonObject(openApi + ("components" to JsonObject(openApi.at("components") + ("schemas" to schemas))))
        assertTrue(contractProblems(mutated).contains("MangaSummary.title: not in the contract"))
    }

    @Test
    fun `every API error code has its own message`() {
        val codes = openApi.at("components", "schemas", "Error", "properties", "code")["enum"]!!.jsonArray.map { it.jsonPrimitive.content }
        val generic = ReadingApiException.of(418, null, "GET /").message
        codes.forEach { code -> assertTrue(code, ReadingApiException.of(400, code, "GET /").message != generic) }
    }

    @Test
    fun `the key goes in the header the contract declares`() {
        val scheme = openApi.at("components", "securitySchemes", "readingApiKey")
        assertEquals("header", scheme["in"]!!.jsonPrimitive.content)
        assertEquals("X-API-Key", scheme["name"]!!.jsonPrimitive.content)
    }

    @Test
    fun `the list accepts the page size the client asks for`() {
        val parameters = openApi.at("paths", "/manga", "get")["parameters"]!!.jsonArray.associate {
            it.jsonObject["name"]!!.jsonPrimitive.content to it.jsonObject["schema"]!!.jsonObject
        }
        assertEquals(setOf("q", "downloaded", "page", "size"), parameters.keys)
        assertTrue(parameters["size"]!!["maximum"]!!.jsonPrimitive.content.toInt() >= ReadingApiClient.PAGE_SIZE)
        assertEquals("boolean", parameters["downloaded"]!!["type"]!!.jsonPrimitive.content)
    }

    private fun contractProblems(contract: JsonObject): List<String> {
        val problems = mutableListOf<String>()
        val paths = contract.at("paths")
        Route.entries.forEach { route ->
            val path = paths["/${route.template}"] as? JsonObject
            if (path?.get("get") == null) problems += "$route: GET /${route.template} is not in the contract"
        }
        val dtos: Map<String, KSerializer<*>> = mapOf(
            "MangaPage" to MangaPageDto.serializer(),
            "MangaSummary" to MangaSummaryDto.serializer(),
            "Manga" to MangaDto.serializer(),
            "ChapterList" to ChapterListDto.serializer(),
            "Chapter" to ChapterDto.serializer(),
            "PageList" to PageListDto.serializer(),
            "Page" to PageDto.serializer(),
        )
        val schemas = contract.at("components", "schemas")
        for ((name, serializer) in dtos) {
            val schema = schemas[name] as? JsonObject
            if (schema == null) {
                problems += "$name: not in the contract"
                continue
            }
            val properties = schema["properties"]?.jsonObject ?: JsonObject(emptyMap())
            val required = schema["required"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty()
            val descriptor = serializer.descriptor
            for (index in 0 until descriptor.elementsCount) {
                val field = descriptor.getElementName(index)
                val property = properties[field]
                if (property == null) {
                    problems += "$name.$field: not in the contract"
                    continue
                }
                // A field the client cannot do without must always be present and never null
                if (!descriptor.isElementOptional(index) && field !in required) problems += "$name.$field: the contract does not require it"
                if (!descriptor.getElementDescriptor(index).isNullable && allowsNull(property)) problems += "$name.$field: the contract allows null"
            }
        }
        return problems
    }

    private fun allowsNull(property: JsonElement): Boolean {
        val schema = property.jsonObject
        val type = schema["type"]
        if (type is JsonPrimitive && type.content == "null") return true
        if (type is JsonArray && type.any { it.jsonPrimitive.content == "null" }) return true
        return listOf("anyOf", "oneOf").any { key -> schema[key]?.jsonArray?.any { allowsNull(it) } == true }
    }

    private fun JsonObject.at(vararg keys: String): JsonObject = keys.fold(this) { node, key -> node[key]!!.jsonObject }
}
