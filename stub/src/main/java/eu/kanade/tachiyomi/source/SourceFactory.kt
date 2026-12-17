// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, stub/src/main/java/eu/kanade/tachiyomi/source/SourceFactory.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
package eu.kanade.tachiyomi.source

/**
 * A factory for creating sources at runtime.
 */
@Suppress("Unused")
interface SourceFactory {
    /**
     * Create a new copy of the sources
     * @return The created sources
     */
    fun createSources(): List<Source>
}
