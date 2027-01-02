package id.neotica.keyboard.input;

import android.os.Build;
import android.view.KeyEvent;
import android.view.inputmethod.InputConnection;

import id.neotica.keyboard.compat.InputConnectionCompat;

/**
 * UTF-16 surrogate-pair, emoji-sequence, and variation-selector aware Backspace helper.
 *
 * <p>On Android 1.6-2.2, blindly calling {@code deleteSurroundingText(1, 0)} splits
 * supplementary Unicode codepoints above U+FFFF in half, leaving an orphaned surrogate
 * in the text buffer. This helper inspects up to 64 UTF-16 code units before the cursor
 * and deletes one complete logical emoji/character atomically:
 * <ul>
 *   <li>surrogate pairs and trailing variation selectors (U+FE0E/U+FE0F)</li>
 *   <li>Fitzpatrick skin-tone sequences (base + U+1F3FB..U+1F3FF)</li>
 *   <li>keycap sequences (base + optional VS16 + U+20E3)</li>
 *   <li>regional-indicator flags (two U+1F1E6..U+1F1FF pairs)</li>
 *   <li>tag-sequence subdivision flags (U+1F3F4 + tags + U+E007F)</li>
 *   <li>ZWJ sequences (joined components around U+200D)</li>
 * </ul>
 */
public final class TextDeletionHelper {

    public static final char VARIATION_SELECTOR_TEXT = '\uFE0E';
    public static final char VARIATION_SELECTOR_EMOJI = '\uFE0F';
    public static final char ZERO_WIDTH_JOINER = '\u200D';
    public static final char KEYCAP_COMBINING = '\u20E3';

    public static final int SKIN_TONE_LIGHT = 0x1F3FB;
    public static final int SKIN_TONE_MEDIUM_LIGHT = 0x1F3FC;
    public static final int SKIN_TONE_MEDIUM = 0x1F3FD;
    public static final int SKIN_TONE_MEDIUM_DARK = 0x1F3FE;
    public static final int SKIN_TONE_DARK = 0x1F3FF;
    public static final int BLACK_FLAG = 0x1F3F4;
    public static final int TAG_CANCEL = 0xE007F;

    private static final int LOOKBEHIND_CODE_UNITS = 64;

    private TextDeletionHelper() {}

    public static boolean isSkinToneModifier(int codePoint) {
        return codePoint >= SKIN_TONE_LIGHT && codePoint <= SKIN_TONE_DARK;
    }

    public static boolean isRegionalIndicator(int codePoint) {
        return codePoint >= 0x1F1E6 && codePoint <= 0x1F1FF;
    }

    /**
     * Computes how many UTF-16 {@code char} units to delete from the end of
     * {@code textBeforeCursor} to remove one logical character or emoji sequence.
     */
    public static int computeDeleteLength(CharSequence textBeforeCursor) {
        if (textBeforeCursor == null || textBeforeCursor.length() == 0) {
            return 1;
        }
        int end = textBeforeCursor.length();
        int pos = consumeTrailingComponent(textBeforeCursor, end);
        while (pos > 0 && textBeforeCursor.charAt(pos - 1) == ZERO_WIDTH_JOINER) {
            int next = consumeTrailingComponent(textBeforeCursor, pos - 1);
            if (next >= pos - 1) {
                break;
            }
            pos = next;
        }
        int deleteLen = end - pos;
        return deleteLen > 0 ? deleteLen : 1;
    }

    /**
     * Consumes one non-ZWJ-joined emoji component ending at {@code end} and returns the new
     * index (exclusive) before that component.
     */
    private static int consumeTrailingComponent(CharSequence text, int end) {
        if (end <= 0) {
            return end;
        }
        int pos = end;
        int lastCodePoint = codePointBefore(text, pos);

        if (isSkinToneModifier(lastCodePoint)) {
            pos -= charCount(lastCodePoint);
            if (pos > 0) {
                char prev = text.charAt(pos - 1);
                if (prev == VARIATION_SELECTOR_EMOJI || prev == VARIATION_SELECTOR_TEXT) {
                    pos--;
                }
            }
            if (pos > 0) {
                int baseCodePoint = codePointBefore(text, pos);
                // Skin-tone modifiers follow emoji bases (symbol planes); avoid consuming
                // preceding ASCII/whitespace in malformed standalone modifier text.
                if (baseCodePoint >= 0x2000) {
                    pos -= charCount(baseCodePoint);
                }
            }
            return pos;
        }

        if (lastCodePoint == KEYCAP_COMBINING) {
            pos -= charCount(lastCodePoint);
            if (pos > 0) {
                char prev = text.charAt(pos - 1);
                if (prev == VARIATION_SELECTOR_EMOJI || prev == VARIATION_SELECTOR_TEXT) {
                    pos--;
                }
            }
            if (pos > 0) {
                pos -= charCount(codePointBefore(text, pos));
            }
            return pos;
        }

        if (lastCodePoint == TAG_CANCEL) {
            pos -= charCount(lastCodePoint);
            while (pos > 0) {
                int cp = codePointBefore(text, pos);
                if (cp >= 0xE0020 && cp <= 0xE007E) {
                    pos -= charCount(cp);
                } else {
                    break;
                }
            }
            if (pos > 0 && codePointBefore(text, pos) == BLACK_FLAG) {
                pos -= charCount(BLACK_FLAG);
            }
            return pos;
        }

        if (isRegionalIndicator(lastCodePoint)) {
            pos -= charCount(lastCodePoint);
            if (pos > 0) {
                int prev = codePointBefore(text, pos);
                if (isRegionalIndicator(prev)) {
                    pos -= charCount(prev);
                }
            }
            return pos;
        }

        if (lastCodePoint == VARIATION_SELECTOR_EMOJI || lastCodePoint == VARIATION_SELECTOR_TEXT) {
            pos -= charCount(lastCodePoint);
            if (pos <= 0) {
                return pos;
            }
            lastCodePoint = codePointBefore(text, pos);
        }
        return pos - charCount(lastCodePoint);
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

        CharSequence before = ic.getTextBeforeCursor(LOOKBEHIND_CODE_UNITS, 0);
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
