package id.neotica.keyboard.input;

import android.text.InputType;

import id.neotica.keyboard.layout.KeyboardLayouts;

/**
 * Pure decision logic for keyboard shortcuts and input-type rules so it can be
 * unit-tested without an Android device:
 * <ul>
 *   <li>Double-space period detection</li>
 *   <li>Auto-space after sentence punctuation</li>
 *   <li>Auto-switch back to letters after an apostrophe on the symbols pages</li>
 *   <li>Password / smart-text input-type classification</li>
 * </ul>
 */
public final class TextInputRules {

    public static final long DOUBLE_SPACE_TIMEOUT_MS = 450L;

    // Compile-time mirrors of newer InputType constants (API 11+)
    private static final int VARIATION_WEB_PASSWORD = 0x000000e0;
    private static final int VARIATION_WEB_EMAIL = 0x000000d0;

    private TextInputRules() {}

    /** True for text password fields (normal, web, visible). */
    public static boolean isPasswordInputType(int inputType) {
        if ((inputType & InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_TEXT) {
            return false;
        }
        int variation = inputType & InputType.TYPE_MASK_VARIATION;
        return variation == InputType.TYPE_TEXT_VARIATION_PASSWORD
                || variation == VARIATION_WEB_PASSWORD
                || variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD;
    }

    /** True for ordinary text fields where smart punctuation shortcuts may apply. */
    public static boolean isEligibleForSmartText(int inputType) {
        if ((inputType & InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_TEXT) {
            return false;
        }
        int variation = inputType & InputType.TYPE_MASK_VARIATION;
        return variation != InputType.TYPE_TEXT_VARIATION_PASSWORD
                && variation != VARIATION_WEB_PASSWORD
                && variation != InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                && variation != InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                && variation != InputType.TYPE_TEXT_VARIATION_URI
                && variation != VARIATION_WEB_EMAIL;
    }

    /** True when the number row should be shown for the given preferences and input type. */
    public static boolean shouldShowNumberRow(
            boolean numberRowEnabled, boolean passwordNumberRowEnabled, int inputType) {
        return numberRowEnabled
                || (passwordNumberRowEnabled && isPasswordInputType(inputType));
    }

    /** True when {@code c} is a sentence punctuation mark (including FH-LTR period/comma glyphs). */
    public static boolean isSentencePunctuation(char c) {
        return c == '.' || c == ',' || c == '?' || c == '!'
                || c == ';' || c == ':'
                || c == '\uE040' || c == '\uE041';
    }

    /**
     * True when a single punctuation character should be followed by an automatic space.
     * Skips non-normal text fields and avoids breaking decimals/thousands separators
     * ({@code 3.14}, {@code 1,000}) by not auto-spacing {@code .}/{@code ,} after a digit.
     */
    public static boolean shouldAutoSpaceAfter(String committed, char charBefore, int inputType) {
        if (!isEligibleForSmartText(inputType)) {
            return false;
        }
        if (committed == null || committed.length() != 1) {
            return false;
        }
        char c = committed.charAt(0);
        if (!isSentencePunctuation(c)) {
            return false;
        }
        boolean periodOrComma = c == '.' || c == ',' || c == '\uE040' || c == '\uE041';
        return !(periodOrComma && Character.isDigit(charBefore));
    }

    /**
     * True when the spacebar press at {@code now} is the second tap of a double-space
     * within {@link #DOUBLE_SPACE_TIMEOUT_MS} and the text before the cursor already ends
     * with the first space.
     */
    public static boolean shouldConvertDoubleSpace(
            boolean enabled,
            int inputType,
            long lastSpaceTime,
            long now,
            CharSequence beforeCursor) {
        if (!enabled || !isEligibleForSmartText(inputType)) {
            return false;
        }
        if (lastSpaceTime <= 0L) {
            return false;
        }
        long elapsed = now - lastSpaceTime;
        if (elapsed < 0L || elapsed > DOUBLE_SPACE_TIMEOUT_MS) {
            return false;
        }
        if (beforeCursor == null || beforeCursor.length() == 0) {
            return false;
        }
        return beforeCursor.charAt(beforeCursor.length() - 1) == ' ';
    }

    public static boolean isApostrophe(String text) {
        return "'".equals(text) || "\u2018".equals(text) || "\u2019".equals(text);
    }

    public static boolean isSymbolsMode(int mode) {
        return mode == KeyboardLayouts.MODE_SYMBOLS_1 || mode == KeyboardLayouts.MODE_SYMBOLS_2;
    }

    /** Period glyph for the active script: FH-LTR p_period or ASCII '.' */
    public static String periodForScript(boolean fhltrActive) {
        return fhltrActive ? String.valueOf((char) 0xE040) : ".";
    }
}
