// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, core/src/main/kotlin/org/chromium/support_lib_boundary/WebViewProviderBoundaryInterface.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
@file:Suppress("ktlint:standard:package-name")

package org.chromium.support_lib_boundary

import java.lang.reflect.InvocationHandler

internal interface WebViewProviderBoundaryInterface {
    fun setAudioMuted(mute: Boolean)
    fun getProfile(): InvocationHandler
    fun addDocumentStartJavaScript(script: String, allowedOriginRules: Array<String>): InvocationHandler
    fun getJavaScriptWorld(worldName: String): Int
    fun addJavaScriptOnEvent(script: String, allowedOriginRules: Array<String>, event: Int, worldName: String): InvocationHandler
    fun addWebMessageListener(jsObjectName: String, allowedOriginRules: Array<String>, listener: InvocationHandler)
    fun addWebMessageListener(jsObjectName: String, allowedOriginRules: Array<String>, listener: InvocationHandler, worldName: String)
}
