package id.neotica.keyboard.input;

import android.os.Build;
import android.view.KeyEvent;
import android.view.inputmethod.InputConnection;

import id.neotica.keyboard.compat.InputConnectionCompat;

/**
 * UTF-16 surrogate-pair and variation-selector aware Backspace helper.
 *
 * <p>On Android 1.6-2.2, blindly calling {@code deleteSurroundingText(1, 0)} splits
 * supplementary Unicode codepoints (all Emoji 17.0 glyphs above U+FFFF) in half,
 * leaving an orphaned high surrogate in the text buffer. This helper inspects up to
 * 3 UTF-16 code units before the cursor so surrogate pairs and trailing variation
 * selectors (U+FE0E / U+FE0F) are always deleted atomically.
 */
public final class TextDeletionHelper {

    public static final char VARIATION_SELECTOR_TEXT = '\uFE0E';
    public static final char VARIATION_SELECTOR_EMOJI = '\uFE0F';

    public static final int SKIN_TONE_LIGHT = 0x1F3FB;
    public static final int SKIN_TONE_MEDIUM_LIGHT = 0x1F3FC;
    public static final int SKIN_TONE_MEDIUM = 0x1F3FD;
    public static final int SKIN_TONE_MEDIUM_DARK = 0x1F3FE;
    public static final int SKIN_TONE_DARK = 0x1F3FF;

    private TextDeletionHelper() {}

    public static boolean isSkinToneModifier(int codePoint) {
        return codePoint >= SKIN_TONE_LIGHT && codePoint <= SKIN_TONE_DARK;
    }

    /**
     * Computes how many UTF-16 {@code char} units to delete from the end of
     * {@code textBeforeCursor} to remove one logical character or emoji.
     *
     * <p>Skin-tone emoji sequences (base emoji, optional variation selector, Fitzpatrick
     * modifier) are treated as one logical unit so Backspace removes the whole emoji.
     */
    public static int computeDeleteLength(CharSequence textBeforeCursor) {
        if (textBeforeCursor == null || textBeforeCursor.length() == 0) {
            return 1;
        }

        int end = textBeforeCursor.length();
        int trailingCodePoint = codePointBefore(textBeforeCursor, end);
        if (isSkinToneModifier(trailingCodePoint)) {
            int deleteLen = charCount(trailingCodePoint);
            int remaining = end - deleteLen;
            if (remaining > 0) {
                char prev = textBeforeCursor.charAt(remaining - 1);
                if (prev == VARIATION_SELECTOR_EMOJI || prev == VARIATION_SELECTOR_TEXT) {
                    deleteLen += 1;
                    remaining -= 1;
                }
            }
            if (remaining > 0) {
                int baseCodePoint = codePointBefore(textBeforeCursor, remaining);
                // Skin-tone modifiers follow emoji bases (symbol planes); avoid consuming
                // preceding ASCII/whitespace in malformed standalone modifier text.
                if (baseCodePoint >= 0x2000) {
                    deleteLen += charCount(baseCodePoint);
                }
            }
            return deleteLen;
        }

        int deleteLen = 0;

        char last = textBeforeCursor.charAt(end - 1);
        if (last == VARIATION_SELECTOR_EMOJI || last == VARIATION_SELECTOR_TEXT) {
            deleteLen += 1;
            end -= 1;
            if (end == 0) {
                return deleteLen;
            }
        }

        if (end >= 2
                && Character.isLowSurrogate(textBeforeCursor.charAt(end - 1))
                && Character.isHighSurrogate(textBeforeCursor.charAt(end - 2))) {
            deleteLen += 2;
        } else {
            deleteLen += 1;
        }

        return deleteLen > 0 ? deleteLen : 1;
    }

    private static int codePointBefore(CharSequence text, int end) {
        char last = text.charAt(end - 1);
        if (Character.isLowSurrogate(last)
                && end >= 2
                && Character.isHighSurrogate(text.charAt(end - 2))) {
            return Character.toCodePoint(text.charAt(end - 2), last);
        }
        return last;
    }

    private static int charCount(int codePoint) {
        return codePoint >= Character.MIN_SUPPLEMENTARY_CODE_POINT ? 2 : 1;
    }

    /**
     * Deletes the current selection (if any on API 9+) or one logical character/emoji
     * before the cursor.
     */
    public static void deleteBackward(InputConnection ic) {
        if (ic == null) {
            return;
        }

        if (Build.VERSION.SDK_INT >= 9) {
            CharSequence selected = InputConnectionCompat.getSelectedText(ic);
            if (selected != null && selected.length() > 0) {
                ic.commitText("", 1);
                return;
            }
        }

        CharSequence before = ic.getTextBeforeCursor(12, 0);
        if (before == null || before.length() == 0) {
            // Fallback for editors with an active selection on API 4-8 or non-standard ICs.
            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL));
            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL));
            return;
        }

        int deleteLen = computeDeleteLength(before);
        ic.deleteSurroundingText(deleteLen, 0);
    }

    /**
     * Computes how many trailing UTF-16 code units form the previous word (to be deleted by the
     * swipe-left-on-Backspace gesture). Trailing whitespace is included with the word, and a
     * whitespace-only run is deleted in full. Returns 0 for null/empty input.
     */
    public static int computeWordDeleteLength(CharSequence textBeforeCursor) {
        if (textBeforeCursor == null || textBeforeCursor.length() == 0) {
            return 0;
        }
        int end = textBeforeCursor.length();
        int i = end;
        while (i > 0 && Character.isWhitespace(textBeforeCursor.charAt(i - 1))) {
            i--;
        }
        while (i > 0 && !Character.isWhitespace(textBeforeCursor.charAt(i - 1))) {
            i--;
        }
        return end - i;
    }

    /**
     * Deletes the current selection (if any) or the previous word before the cursor.
     * Surrogate pairs and variation selectors are included atomically because word boundaries
     * are computed on full UTF-16 code units.
     */
    public static void deletePreviousWord(InputConnection ic) {
        if (ic == null) {
            return;
        }

        if (Build.VERSION.SDK_INT >= 9) {
            CharSequence selected = InputConnectionCompat.getSelectedText(ic);
            if (selected != null && selected.length() > 0) {
                ic.commitText("", 1);
                return;
            }
        }

        CharSequence before = ic.getTextBeforeCursor(128, 0);
        if (before == null || before.length() == 0) {
            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL));
            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL));
            return;
        }

        int deleteLen = computeWordDeleteLength(before);
        if (deleteLen <= 0) {
            deleteBackward(ic);
            return;
        }
        ic.deleteSurroundingText(deleteLen, 0);
    }
}
