// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, core/src/main/kotlin/keiyoushi/utils/Context.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
package keiyoushi.utils

import android.app.Application
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

val applicationContext: Application = Injekt.get()
