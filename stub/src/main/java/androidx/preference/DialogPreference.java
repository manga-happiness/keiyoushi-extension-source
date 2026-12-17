// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source,
// stub/src/main/java/androidx/preference/DialogPreference.java,
// f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
package androidx.preference;

import android.content.Context;

@SuppressWarnings("unused")
public abstract class DialogPreference extends Preference {

  public DialogPreference(Context context) {
    super(context);
    throw new RuntimeException("Stub!");
  }

  public CharSequence getDialogTitle() {
    throw new RuntimeException("Stub!");
  }

  public void setDialogTitle(CharSequence dialogTitle) {
    throw new RuntimeException("Stub!");
  }

  public CharSequence getDialogMessage() {
    throw new RuntimeException("Stub!");
  }

  public void setDialogMessage(CharSequence dialogMessage) {
    throw new RuntimeException("Stub!");
  }
}
