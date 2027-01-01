package id.neotica.keyboard.view;

import android.content.Context;
import android.os.Build;

import id.neotica.keyboard.compat.DynamicColorCompat;

/**
 * Immutable color palette for Neotica Keyboard (Neotica Indigo default, optional Light theme,
 * and dynamic Material You colors on supported Android 12+ devices).
 */
public final class KeyboardTheme {

    public final boolean isLight;
    public final int bgTop;
    public final int bgBottom;
    public final int topDivider;
    public final int keyCharBg;
    public final int keyCharPressed;
    public final int keyCharShadow;
    public final int keyModBg;
    public final int keyModPressed;
    public final int keySpaceBg;
    public final int accentBg;
    public final int accentPressed;
    public final int accentText;
    public final int textPrimary;
    public final int textSecondary;
    public final int textHint;
    public final int popupBg;
    public final int popupBorder;
    public final int popupSelectedBg;
    public final int tabBarBg;
    public final int tabIndicator;

    private KeyboardTheme(
            boolean isLight,
            int bgTop,
            int bgBottom,
            int topDivider,
            int keyCharBg,
            int keyCharPressed,
            int keyCharShadow,
            int keyModBg,
            int keyModPressed,
            int keySpaceBg,
            int accentBg,
            int accentPressed,
            int accentText,
            int textPrimary,
            int textSecondary,
            int textHint,
            int popupBg,
            int popupBorder,
            int popupSelectedBg,
            int tabBarBg,
            int tabIndicator) {
        this.isLight = isLight;
        this.bgTop = bgTop;
        this.bgBottom = bgBottom;
        this.topDivider = topDivider;
        this.keyCharBg = keyCharBg;
        this.keyCharPressed = keyCharPressed;
        this.keyCharShadow = keyCharShadow;
        this.keyModBg = keyModBg;
        this.keyModPressed = keyModPressed;
        this.keySpaceBg = keySpaceBg;
        this.accentBg = accentBg;
        this.accentPressed = accentPressed;
        this.accentText = accentText;
        this.textPrimary = textPrimary;
        this.textSecondary = textSecondary;
        this.textHint = textHint;
        this.popupBg = popupBg;
        this.popupBorder = popupBorder;
        this.popupSelectedBg = popupSelectedBg;
        this.tabBarBg = tabBarBg;
        this.tabIndicator = tabIndicator;
    }

    /** Default Neotica Indigo dark palette matching NeoticaUI. */
    public static final KeyboardTheme INDIGO = new KeyboardTheme(
            false,
            0xFF181633, // bgTop
            0xFF1F1C42, // bgBottom
            0xFF788ACC, // topDivider (1dp hairline)
            0xFF292653, // keyCharBg
            0xFF464B8C, // keyCharPressed
            0xFF121028, // keyCharShadow
            0xFF24214A, // keyModBg
            0xFF3E427A, // keyModPressed
            0xFF2E2B5C, // keySpaceBg
            0xFF788ACC, // accentBg (Caps Lock, Enter, active Emoji tab)
            0xFF9AAEFF, // accentPressed
            0xFF181633, // accentText (high contrast dark indigo on #788ACC)
            0xFFF8F9FF, // textPrimary
            0xFFC8D4FF, // textSecondary
            0xFF8D99D4, // textHint
            0xFF24214A, // popupBg
            0xFF788ACC, // popupBorder
            0xFF464B8C, // popupSelectedBg
            0xFF181633, // tabBarBg
            0xFF9AAEFF  // tabIndicator
    );

    /** Optional Light palette retaining Neotica periwinkle accents. */
    public static final KeyboardTheme LIGHT = new KeyboardTheme(
            true,
            0xFFE8ECF7, // bgTop
            0xFFDCE2F2, // bgBottom
            0xFF788ACC, // topDivider
            0xFFFFFFFF, // keyCharBg
            0xFFD2DCFA, // keyCharPressed
            0xFFB7C0DB, // keyCharShadow
            0xFFCFD6EB, // keyModBg
            0xFFB4C0E3, // keyModPressed
            0xFFFFFFFF, // keySpaceBg
            0xFF5D70B8, // accentBg
            0xFF788ACC, // accentPressed
            0xFFF8F9FF, // accentText
            0xFF1F1C42, // textPrimary
            0xFF3D4270, // textSecondary
            0xFF6B73A1, // textHint
            0xFFFFFFFF, // popupBg
            0xFF788ACC, // popupBorder
            0xFFD2DCFA, // popupSelectedBg
            0xFFE8ECF7, // tabBarBg
            0xFF5D70B8  // tabIndicator
    );

    public static KeyboardTheme forLight(boolean light) {
        return light ? LIGHT : INDIGO;
    }

    /**
     * Returns true only on Android 12+ (API 31+) devices that expose the system Material You
     * tonal color resources. Unsupported versions/OEMs must hide/disable the Material You option.
     */
    public static boolean isDynamicSupported(Context context) {
        return dynamic(context) != null;
    }

    /**
     * Builds a dynamic Material You theme from {@code android:color/system_*} resources, matching
     * the current system light/dark configuration. Returns {@code null} on unsupported versions
     * (API < 31) or when any required system color resource is unavailable, so callers can fall
     * back safely.
     */
    public static KeyboardTheme dynamic(Context context) {
        if (context == null || Build.VERSION.SDK_INT < 31) {
            return null;
        }
        // Isolate API 31+ / API 8+ field references (Configuration.uiMode) in a compat class
        // that is only loaded on Android 12+, keeping Android 1.6-2.3 Dalvik verification clean.
        try {
            return DynamicColorCompat.build(context);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    /** Visible to the compat helper for constructing a palette from resolved colors. */
    public static KeyboardTheme fromDynamicColors(boolean light, int[] c) {
        return new KeyboardTheme(
                light,
                c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7], c[8], c[9],
                c[10], c[11], c[12], c[13], c[14], c[15], c[16], c[17], c[18], c[19]);
    }
}
