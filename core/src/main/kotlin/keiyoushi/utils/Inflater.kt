// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, core/src/main/kotlin/keiyoushi/utils/Inflater.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
package keiyoushi.utils

import okio.Buffer
import okio.InflaterSource
import okio.Source
import java.util.zip.Inflater

/**
 * Inflates this source, returning the decompressed bytes in a [Buffer]. The source is read fully and closed.
 *
 * @param nowrap `true` for a raw DEFLATE stream, `false` (default) for zlib
 * @return a [Buffer] holding the decompressed bytes
 */
fun Source.inflate(nowrap: Boolean = false): Buffer = InflaterSource(this, Inflater(nowrap)).use { Buffer().apply { writeAll(it) } }

/**
 * Inflates this byte array and returns the decompressed bytes.
 *
 * @param nowrap `true` for a raw DEFLATE stream, `false` (default) for zlib
 * @return the decompressed bytes
 */
fun ByteArray.inflate(nowrap: Boolean = false): ByteArray = Buffer().write(this).inflate(nowrap).readByteArray()
