package id.neotica.keyboard.input;

import android.content.Context;
import android.os.Build;

import java.lang.reflect.Method;

/**
 * Detects whether the current OS can shape Fitzpatrick emoji skin-tone sequences.
 *
 * <p>Supported on:
 * <ul>
 *   <li>Stock Android 7.0+ (API 24+), whose system color emoji font handles skin-tone
 *       modifiers.</li>
 *   <li>NeoticaOS releases with the NEMO emoji sequence engine
 *       ({@code ro.neotica.emoji_sequences=1}).</li>
 * </ul>
 * Unsupported devices hide the picker and never emit modifier sequences.
 */
public final class EmojiSkinToneSupport {

    public static final int MIN_SYSTEM_SDK = 24;

    private EmojiSkinToneSupport() {}

    /** Pure decision logic (visible for unit tests). */
    public static boolean isSupportedFor(int sdkInt, boolean neoticaEmojiSequences) {
        return sdkInt >= MIN_SYSTEM_SDK || neoticaEmojiSequences;
    }

    public static boolean isSupported(Context context) {
        if (Build.VERSION.SDK_INT >= MIN_SYSTEM_SDK) {
            return true;
        }
        return isNeoticaEmojiSequencesEnabled();
    }

    private static boolean isNeoticaEmojiSequencesEnabled() {
        try {
            Class<?> systemProperties = Class.forName("android.os.SystemProperties");
            Method get = systemProperties.getMethod("get", String.class, String.class);
            Object value = get.invoke(null, "ro.neotica.emoji_sequences", "0");
            return "1".equals(String.valueOf(value).trim());
        } catch (Throwable ignored) {
            return false;
        }
    }
}
