package id.neotica.keyboard.input;

import android.view.inputmethod.InputConnection;

import id.neotica.keyboard.layout.FhltrGlyphs;

/**
 * Smart context-aware composer for the FH-LTR 2016 left-to-right abugida script.
 *
 * <p>Implements the FH-LTR 2016 v0.2.0 composition rules from {@code fh_ltr_2016_spec.json}
 * together with the no-vowel-stacking rule:
 * <ul>
 *   <li>Digraph {@code n + g -> c_ng (U+E015)}: typing {@code G} immediately after
 *       {@code N (U+E00D)} replaces {@code U+E00D} with {@code U+E015}.</li>
 *   <li>Word-initial vowels ({@code a, i, u, e, o}) emit their full-size consonant-sized
 *       glyphs: {@code s_a_init U+E037}, {@code s_i_init U+E038}, {@code s_u_init U+E035},
 *       {@code s_e_init U+E036}, {@code s_o_init U+E000}.</li>
 *   <li>Combining diacritics ({@code v_a..v_u U+E030..U+E034}) attach <em>only</em> after a
 *       consonant base. A vowel can never be stacked onto another vowel: when the preceding
 *       glyph is already a vowel (combining mark or full-size initial-vowel glyph), the new
 *       vowel is emitted as its full-size initial-vowel glyph instead (e.g. {@code b + a + i}
 *       becomes {@code c_b + v_a + s_i_init}; {@code a + i} becomes
 *       {@code s_a_init + s_i_init}).</li>
 *   <li>Shift flips the context choice as a manual override: after a consonant base it forces
 *       the full-size initial glyph, at word start it forces the combining mark, and on
 *       {@code N}/{@code G} it emits {@code c_ng} directly.</li>
 * </ul>
 */
public final class FhltrComposer {

    /** Immutable edit instruction produced by {@link #composeKey}. */
    public static final class CommitAction {
        public final int deleteBeforeCount;
        public final String textToCommit;

        public CommitAction(int deleteBeforeCount, String textToCommit) {
            this.deleteBeforeCount = deleteBeforeCount;
            this.textToCommit = textToCommit;
        }
    }

    private FhltrComposer() {}

    /**
     * Returns true only when {@code textBeforeCursor} ends with an FH-LTR consonant base.
     * Vowels never stack: after an initial-vowel glyph or a combining vowel, the next vowel
     * uses its full-size initial-vowel glyph instead of a combining mark.
     */
    public static boolean isCombinableContext(CharSequence textBeforeCursor) {
        if (textBeforeCursor == null || textBeforeCursor.length() == 0) {
            return false;
        }
        char prev = textBeforeCursor.charAt(textBeforeCursor.length() - 1);
        return FhltrGlyphs.isConsonantBase(prev);
    }

    private static int initialVowelGlyphFor(int vowelCodePoint) {
        if (vowelCodePoint == FhltrGlyphs.V_A) {
            return FhltrGlyphs.S_A_INIT;
        }
        if (vowelCodePoint == FhltrGlyphs.V_I) {
            return FhltrGlyphs.S_I_INIT;
        }
        if (vowelCodePoint == FhltrGlyphs.V_U) {
            return FhltrGlyphs.S_U_INIT;
        }
        if (vowelCodePoint == FhltrGlyphs.V_E) {
            return FhltrGlyphs.S_E_INIT;
        }
        return FhltrGlyphs.S_O_INIT;
    }

    /**
     * Resolves the edit action for an FH-LTR key press given Shift state and the text
     * immediately preceding the cursor.
     */
    public static CommitAction composeKey(int keyCode, boolean shifted, CharSequence textBeforeCursor) {
        // Direct NG via Shift on N or G
        if (shifted && (keyCode == FhltrGlyphs.C_N || keyCode == FhltrGlyphs.C_G)) {
            return new CommitAction(0, String.valueOf((char) FhltrGlyphs.C_NG));
        }

        // Automatic digraph: c_n (U+E00D) + c_g (U+E006) -> c_ng (U+E015)
        if (!shifted
                && keyCode == FhltrGlyphs.C_G
                && textBeforeCursor != null
                && textBeforeCursor.length() > 0
                && textBeforeCursor.charAt(textBeforeCursor.length() - 1) == (char) FhltrGlyphs.C_N) {
            return new CommitAction(1, String.valueOf((char) FhltrGlyphs.C_NG));
        }

        // Smart context + Shift override for vowels
        if (FhltrGlyphs.isCombiningVowel(keyCode)) {
            boolean combinable = isCombinableContext(textBeforeCursor);
            boolean useCombining = shifted ? !combinable : combinable;
            int cp = useCombining ? keyCode : initialVowelGlyphFor(keyCode);
            return new CommitAction(0, String.valueOf((char) cp));
        }

        return new CommitAction(0, new String(Character.toChars(keyCode)));
    }

    /** Executes a {@link CommitAction} against an {@link InputConnection}. */
    public static void apply(InputConnection ic, CommitAction action) {
        if (ic == null || action == null) {
            return;
        }
        if (action.deleteBeforeCount > 0) {
            ic.deleteSurroundingText(action.deleteBeforeCount, 0);
        }
        if (action.textToCommit != null && action.textToCommit.length() > 0) {
            ic.commitText(action.textToCommit, 1);
        }
    }
}
