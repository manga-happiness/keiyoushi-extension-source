// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, core/src/main/kotlin/org/chromium/support_lib_boundary/WebMessagePayloadBoundaryInterface.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
@file:Suppress("ktlint:standard:package-name")

package org.chromium.support_lib_boundary

internal interface WebMessagePayloadBoundaryInterface {
    fun getType(): Int
    fun getAsString(): String?
    fun getAsArrayBuffer(): ByteArray
}
