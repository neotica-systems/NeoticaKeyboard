package id.neotica.keyboard.compat;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;

import id.neotica.keyboard.view.KeyboardTheme;

/**
 * Dynamic Material You color resolver using Android 12+ (API 31) system color resources.
 *
 * <p>This class is only loaded after {@code Build.VERSION.SDK_INT >= 31} is verified by
 * {@link KeyboardTheme#dynamic(Context)}, keeping API 8+ field references such as
 * {@code Configuration.uiMode} out of Android 1.6-2.3 Dalvik class verification.
 */
public final class DynamicColorCompat {

    private DynamicColorCompat() {}

    private static final String[] DARK_NAMES = {
            "system_neutral1_900", // bgTop
            "system_neutral1_800", // bgBottom
            "system_accent1_600", // topDivider
            "system_neutral2_700", // keyCharBg
            "system_neutral2_600", // keyCharPressed
            "system_neutral1_1000", // keyCharShadow
            "system_neutral1_700", // keyModBg
            "system_neutral2_500", // keyModPressed
            "system_neutral2_800", // keySpaceBg
            "system_accent1_300", // accentBg
            "system_accent1_200", // accentPressed
            "system_accent1_900", // accentText
            "system_neutral1_50", // textPrimary
            "system_neutral1_200", // textSecondary
            "system_neutral1_300", // textHint
            "system_neutral1_800", // popupBg
            "system_accent1_400", // popupBorder
            "system_accent1_700", // popupSelectedBg
            "system_neutral1_900", // tabBarBg
            "system_accent1_300" // tabIndicator
    };

    private static final String[] LIGHT_NAMES = {
            "system_neutral1_50", // bgTop
            "system_neutral1_100", // bgBottom
            "system_accent1_600", // topDivider
            "system_neutral1_0", // keyCharBg
            "system_accent1_100", // keyCharPressed
            "system_neutral1_300", // keyCharShadow
            "system_neutral2_200", // keyModBg
            "system_neutral2_300", // keyModPressed
            "system_neutral1_0", // keySpaceBg
            "system_accent1_600", // accentBg
            "system_accent1_500", // accentPressed
            "system_accent1_0", // accentText
            "system_neutral1_900", // textPrimary
            "system_neutral1_700", // textSecondary
            "system_neutral1_500", // textHint
            "system_neutral1_0", // popupBg
            "system_accent1_600", // popupBorder
            "system_accent1_100", // popupSelectedBg
            "system_neutral1_100", // tabBarBg
            "system_accent1_600" // tabIndicator
    };

    /** Builds the dynamic palette or returns {@code null} if resources are unavailable. */
    public static KeyboardTheme build(Context context) {
        if (context == null) {
            return null;
        }
        Resources res;
        Configuration cfg;
        try {
            res = context.getResources();
            cfg = res != null ? res.getConfiguration() : null;
        } catch (RuntimeException ignored) {
            return null;
        }
        if (res == null) {
            return null;
        }
        boolean night = cfg != null
                && (cfg.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        String[] names = night ? DARK_NAMES : LIGHT_NAMES;
        int[] colors = new int[names.length];
        for (int i = 0; i < names.length; i++) {
            int color = resolveSystemColor(res, names[i]);
            if (color == 0) {
                return null;
            }
            colors[i] = color;
        }
        return KeyboardTheme.fromDynamicColors(!night, colors);
    }

    private static int resolveSystemColor(Resources res, String name) {
        int id;
        try {
            id = res.getIdentifier(name, "color", "android");
        } catch (RuntimeException ignored) {
            return 0;
        }
        if (id == 0) {
            return 0;
        }
        try {
            return res.getColor(id);
        } catch (RuntimeException ignored) {
            return 0;
        }
    }
}
