package id.neotica.keyboard.input;

import android.view.inputmethod.InputConnection;

import org.junit.Test;

import id.neotica.keyboard.layout.FhltrGlyphs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

public class FhltrComposerTest {

    @Test
    public void digraphNPlusGReplacesNWithNg() {
        String beforeN = String.valueOf((char) FhltrGlyphs.C_N);
        FhltrComposer.CommitAction action =
                FhltrComposer.composeKey(FhltrGlyphs.C_G, false, beforeN);

        assertEquals(1, action.deleteBeforeCount);
        assertEquals(String.valueOf((char) FhltrGlyphs.C_NG), action.textToCommit);

        InputConnection ic = mock(InputConnection.class);
        FhltrComposer.apply(ic, action);
        verify(ic).deleteSurroundingText(1, 0);
        verify(ic).commitText(String.valueOf((char) FhltrGlyphs.C_NG), 1);
    }

    @Test
    public void gNotPrecededByNCommitsNormalG() {
        String beforeB = String.valueOf((char) FhltrGlyphs.C_B);
        FhltrComposer.CommitAction action =
                FhltrComposer.composeKey(FhltrGlyphs.C_G, false, beforeB);

        assertEquals(0, action.deleteBeforeCount);
        assertEquals(String.valueOf((char) FhltrGlyphs.C_G), action.textToCommit);

        InputConnection ic = mock(InputConnection.class);
        FhltrComposer.apply(ic, action);
        verify(ic, never()).deleteSurroundingText(1, 0);
        verify(ic).commitText(String.valueOf((char) FhltrGlyphs.C_G), 1);
    }

    @Test
    public void shiftOnNOrGEmitsDirectNg() {
        assertEquals(
                String.valueOf((char) FhltrGlyphs.C_NG),
                FhltrComposer.composeKey(FhltrGlyphs.C_N, true, "").textToCommit);
        assertEquals(
                String.valueOf((char) FhltrGlyphs.C_NG),
                FhltrComposer.composeKey(FhltrGlyphs.C_G, true, "").textToCommit);
    }

    @Test
    public void vowelsAfterConsonantEmitCombiningDiacritics() {
        String afterB = String.valueOf((char) FhltrGlyphs.C_B);
        assertTrue(FhltrComposer.isCombinableContext(afterB));

        assertEquals(String.valueOf((char) FhltrGlyphs.V_A),
                FhltrComposer.composeKey(FhltrGlyphs.V_A, false, afterB).textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.V_E),
                FhltrComposer.composeKey(FhltrGlyphs.V_E, false, afterB).textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.V_I),
                FhltrComposer.composeKey(FhltrGlyphs.V_I, false, afterB).textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.V_O),
                FhltrComposer.composeKey(FhltrGlyphs.V_O, false, afterB).textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.V_U),
                FhltrComposer.composeKey(FhltrGlyphs.V_U, false, afterB).textToCommit);
    }

    @Test
    public void wordInitialVowelsEmitFullSizeGlyphs() {
        assertFalse(FhltrComposer.isCombinableContext(""));
        assertFalse(FhltrComposer.isCombinableContext(" "));
        assertFalse(FhltrComposer.isCombinableContext(String.valueOf((char) FhltrGlyphs.P_PERIOD)));

        assertEquals(String.valueOf((char) FhltrGlyphs.S_A_INIT),
                FhltrComposer.composeKey(FhltrGlyphs.V_A, false, "").textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.S_I_INIT),
                FhltrComposer.composeKey(FhltrGlyphs.V_I, false, "").textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.S_U_INIT),
                FhltrComposer.composeKey(FhltrGlyphs.V_U, false, "").textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.S_E_INIT),
                FhltrComposer.composeKey(FhltrGlyphs.V_E, false, " ").textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.S_O_INIT),
                FhltrComposer.composeKey(FhltrGlyphs.V_O, false,
                        String.valueOf((char) FhltrGlyphs.P_PERIOD)).textToCommit);
    }

    @Test
    public void secondVowelAfterInitialVowelUsesFullInitialGlyph() {
        String afterInitA = String.valueOf((char) FhltrGlyphs.S_A_INIT);
        String afterInitI = String.valueOf((char) FhltrGlyphs.S_I_INIT);
        String afterInitO = String.valueOf((char) FhltrGlyphs.S_O_INIT);
        assertFalse(FhltrComposer.isCombinableContext(afterInitA));
        assertFalse(FhltrComposer.isCombinableContext(afterInitI));
        assertFalse(FhltrComposer.isCombinableContext(afterInitO));

        // Vowels never stack: a second vowel after an initial vowel uses its full-size form.
        assertEquals(String.valueOf((char) FhltrGlyphs.S_I_INIT),
                FhltrComposer.composeKey(FhltrGlyphs.V_I, false, afterInitA).textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.S_E_INIT),
                FhltrComposer.composeKey(FhltrGlyphs.V_E, false, afterInitA).textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.S_U_INIT),
                FhltrComposer.composeKey(FhltrGlyphs.V_U, false, afterInitO).textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.S_A_INIT),
                FhltrComposer.composeKey(FhltrGlyphs.V_A, false, afterInitI).textToCommit);
    }

    @Test
    public void vowelAfterCombiningVowelUsesFullInitialGlyph() {
        String afterMarkE = String.valueOf((char) FhltrGlyphs.V_E);
        String afterMarkI = String.valueOf((char) FhltrGlyphs.V_I);
        assertFalse(FhltrComposer.isCombinableContext(afterMarkE));
        assertFalse(FhltrComposer.isCombinableContext(afterMarkI));

        // Mid-word hiatus cannot stack on the existing vowel; the second vowel is full-size.
        assertEquals(String.valueOf((char) FhltrGlyphs.S_O_INIT),
                FhltrComposer.composeKey(FhltrGlyphs.V_O, false, afterMarkE).textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.S_A_INIT),
                FhltrComposer.composeKey(FhltrGlyphs.V_A, false, afterMarkI).textToCommit);

        // b + a + i -> c_b + v_a + s_i_init (first vowel attaches to the consonant,
        // the second vowel cannot stack on v_a and becomes the full initial glyph).
        String afterB = String.valueOf((char) FhltrGlyphs.C_B);
        FhltrComposer.CommitAction a = FhltrComposer.composeKey(FhltrGlyphs.V_A, false, afterB);
        assertEquals(String.valueOf((char) FhltrGlyphs.V_A), a.textToCommit);
        String beforeI = afterB + a.textToCommit;
        assertEquals(String.valueOf((char) FhltrGlyphs.S_I_INIT),
                FhltrComposer.composeKey(FhltrGlyphs.V_I, false, beforeI).textToCommit);
    }

    @Test
    public void shiftOverridesSmartVowelContext() {
        String afterB = String.valueOf((char) FhltrGlyphs.C_B);

        // Shift after consonant forces the full-size word-initial glyph
        assertEquals(String.valueOf((char) FhltrGlyphs.S_A_INIT),
                FhltrComposer.composeKey(FhltrGlyphs.V_A, true, afterB).textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.S_I_INIT),
                FhltrComposer.composeKey(FhltrGlyphs.V_I, true, afterB).textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.S_U_INIT),
                FhltrComposer.composeKey(FhltrGlyphs.V_U, true, afterB).textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.S_E_INIT),
                FhltrComposer.composeKey(FhltrGlyphs.V_E, true, afterB).textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.S_O_INIT),
                FhltrComposer.composeKey(FhltrGlyphs.V_O, true, afterB).textToCommit);

        // Shift at word start forces the combining/floating mark
        assertEquals(String.valueOf((char) FhltrGlyphs.V_A),
                FhltrComposer.composeKey(FhltrGlyphs.V_A, true, "").textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.V_I),
                FhltrComposer.composeKey(FhltrGlyphs.V_I, true, "").textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.V_U),
                FhltrComposer.composeKey(FhltrGlyphs.V_U, true, "").textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.V_E),
                FhltrComposer.composeKey(FhltrGlyphs.V_E, true, "").textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.V_O),
                FhltrComposer.composeKey(FhltrGlyphs.V_O, true, "").textToCommit);
    }
}
