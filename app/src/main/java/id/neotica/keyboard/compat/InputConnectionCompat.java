package id.neotica.keyboard.compat;

import android.view.inputmethod.InputConnection;

/**
 * Isolated API 9+ InputConnection helpers.
 *
 * <p>Only invoke behind {@code Build.VERSION.SDK_INT >= 9} so Android 1.6-2.2 Dalvik
 * never resolves {@code InputConnection.getSelectedText(int)}.
 */
public final class InputConnectionCompat {

    private InputConnectionCompat() {}

    public static CharSequence getSelectedText(InputConnection ic) {
        if (ic == null) {
            return null;
        }
        return ic.getSelectedText(0);
    }
}
