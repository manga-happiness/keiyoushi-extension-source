// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, core/src/test/kotlin/keiyoushi/network/DeflateTest.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
package keiyoushi.network

import okio.Buffer
import okio.DeflaterSink
import okio.buffer
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.zip.Deflater

class DeflateTest {

    @Test
    fun decodesZlibAndRawDeflate() {
        val text = "deflate body ".repeat(20)
        for (nowrap in listOf(false, true)) {
            val compressed = Buffer()
            DeflaterSink(compressed, Deflater(Deflater.DEFAULT_COMPRESSION, nowrap)).buffer().use { it.writeUtf8(text) }
            assertEquals(text, Deflate.decompress(compressed).buffer().readUtf8())
        }
    }

    @Test
    fun emptyBody() = assertEquals("", Deflate.decompress(Buffer()).buffer().readUtf8())
}
