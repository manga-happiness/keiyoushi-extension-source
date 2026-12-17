// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, core/src/main/kotlin/keiyoushi/source/internal/Once.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
package keiyoushi.source.internal

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Runs [block] until it succeeds once; later and waiting calls get that result. */
internal fun <T> once(block: suspend () -> T): suspend () -> T {
    val lock = Mutex()
    var done = false
    var value: T? = null
    return {
        lock.withLock {
            if (!done) {
                value = block()
                done = true
            }
            @Suppress("UNCHECKED_CAST")
            value as T
        }
    }
}
