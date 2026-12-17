// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, core/src/main/kotlin/org/chromium/support_lib_boundary/WebViewProviderFactoryBoundaryInterface.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
@file:Suppress("ktlint:standard:package-name")

package org.chromium.support_lib_boundary

import android.webkit.WebView
import java.lang.reflect.InvocationHandler

internal interface WebViewProviderFactoryBoundaryInterface {
    val webkitToCompatConverter: InvocationHandler
    val supportedFeatures: Array<String>
    fun createWebView(webView: WebView): InvocationHandler
}
