// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, core/src/main/kotlin/org/chromium/support_lib_boundary/WebSettingsBoundaryInterface.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
@file:Suppress("ktlint:standard:package-name")

package org.chromium.support_lib_boundary

internal interface WebSettingsBoundaryInterface {
    fun setUserAgentMetadataFromMap(uaMetadata: MutableMap<String, Any>)
    val userAgentMetadataMap: MutableMap<String, Any>
}
