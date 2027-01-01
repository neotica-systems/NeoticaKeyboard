package id.neotica.keyboard.input;

import android.view.inputmethod.InputConnection;

import id.neotica.keyboard.layout.FhltrGlyphs;

/**
 * Smart context-aware composer for the FH-LTR 2016 left-to-right abugida script.
 *
 * <p>Implements the canonical v0.2.0 composition rules from {@code fh_ltr_2016_spec.json}:
 * <ul>
 *   <li>Digraph {@code n + g -> c_ng (U+E015)}: typing {@code G} immediately after
 *       {@code N (U+E00D)} replaces {@code U+E00D} with {@code U+E015}.</li>
 *   <li>Word-initial vowels ({@code a, i, u, e, o}) emit their full-size consonant-sized
 *       glyphs: {@code s_a_init U+E037}, {@code s_i_init U+E038}, {@code s_u_init U+E035},
 *       {@code s_e_init U+E036}, {@code s_o_init U+E000}.</li>
 *   <li>After a consonant base, a full-size initial-vowel glyph, or a floating/combining mark,
 *       vowels emit combining diacritics ({@code v_a..v_u U+E030..U+E034}) that stack above the
 *       preceding glyph (mid-word hiatus uses the floating-mark form). After {@code s_i_init}
 *       the following combining vowel occupies the top-right floating-mark slot.</li>
 *   <li>Shift flips the context choice: after a consonant base it forces the full-size initial
 *       glyph, at word start it forces the combining/floating mark, and on {@code N}/{@code G}
 *       it emits {@code c_ng} directly.</li>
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
     * Returns true if {@code textBeforeCursor} ends with an FH-LTR glyph that a following vowel
     * can attach to or stack after: a consonant base, a full-size initial vowel, or a
     * combining/floating vowel mark.
     */
    public static boolean isCombinableContext(CharSequence textBeforeCursor) {
        if (textBeforeCursor == null || textBeforeCursor.length() == 0) {
            return false;
        }
        char prev = textBeforeCursor.charAt(textBeforeCursor.length() - 1);
        return FhltrGlyphs.isConsonantBase(prev)
                || FhltrGlyphs.isInitialVowel(prev)
                || FhltrGlyphs.isCombiningVowel(prev);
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
