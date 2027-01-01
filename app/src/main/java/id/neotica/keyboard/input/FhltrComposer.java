package id.neotica.keyboard.input;

import android.view.inputmethod.InputConnection;

import id.neotica.keyboard.layout.FhltrGlyphs;

/**
 * Smart context-aware composer for the FH-LTR 2016 left-to-right abugida script.
 *
 * <p>Implements the canonical composition rules from {@code fh_ltr_2016_spec.json}:
 * <ul>
 *   <li>Digraph {@code n + g -> c_ng (U+E015)}: typing {@code G} immediately after
 *       {@code N (U+E00D)} replaces {@code U+E00D} with {@code U+E015}.</li>
 *   <li>Smart vowel context + Shift override:
 *     <ul>
 *       <li>Immediately after a consonant base ({@code U+E001..U+E018} or {@code s_carrier U+E000}),
 *           vowels {@code a, e, i, o, u} emit combining diacritics above ({@code U+E030..U+E034}).</li>
 *       <li>At word-start or standalone (not preceded by a consonant base), {@code u}, {@code e},
 *           and {@code o} emit standalone full glyphs ({@code s_u_init U+E035},
 *           {@code s_e_full U+E036}, {@code s_carrier U+E000}), while {@code a} and {@code i}
 *           emit floating marks ({@code v_a U+E030}, {@code v_i U+E032}).</li>
 *       <li>Engaging Shift flips standalone &lt;-&gt; combining for {@code u/e/o}, adds carrier
 *           base ({@code s_carrier + v_a/v_i}) for {@code a/i}, and emits direct {@code c_ng}
 *           on {@code N}/{@code G}.</li>
 *     </ul>
 *   </li>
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

    /** Returns true if {@code textBeforeCursor} ends with an FH-LTR consonant base. */
    public static boolean isCombinableContext(CharSequence textBeforeCursor) {
        if (textBeforeCursor == null || textBeforeCursor.length() == 0) {
            return false;
        }
        char prev = textBeforeCursor.charAt(textBeforeCursor.length() - 1);
        return FhltrGlyphs.isConsonantBase(prev);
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

            if (keyCode == FhltrGlyphs.V_U) {
                int cp = useCombining ? FhltrGlyphs.V_U : FhltrGlyphs.S_U_INIT;
                return new CommitAction(0, String.valueOf((char) cp));
            }
            if (keyCode == FhltrGlyphs.V_E) {
                int cp = useCombining ? FhltrGlyphs.V_E : FhltrGlyphs.S_E_FULL;
                return new CommitAction(0, String.valueOf((char) cp));
            }
            if (keyCode == FhltrGlyphs.V_O) {
                int cp = useCombining ? FhltrGlyphs.V_O : FhltrGlyphs.S_CARRIER;
                return new CommitAction(0, String.valueOf((char) cp));
            }
            if (keyCode == FhltrGlyphs.V_A || keyCode == FhltrGlyphs.V_I) {
                if (shifted) {
                    String carried = new String(new char[]{
                            (char) FhltrGlyphs.S_CARRIER,
                            (char) keyCode
                    });
                    return new CommitAction(0, carried);
                }
                return new CommitAction(0, String.valueOf((char) keyCode));
            }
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
