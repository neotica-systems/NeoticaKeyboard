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
    public void standaloneVowelsAtWordStartOrAfterSpaceUseStandaloneForms() {
        assertFalse(FhltrComposer.isCombinableContext(""));
        assertFalse(FhltrComposer.isCombinableContext(" "));
        assertFalse(FhltrComposer.isCombinableContext(String.valueOf((char) FhltrGlyphs.V_E)));

        assertEquals(String.valueOf((char) FhltrGlyphs.S_U_INIT),
                FhltrComposer.composeKey(FhltrGlyphs.V_U, false, "").textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.S_E_FULL),
                FhltrComposer.composeKey(FhltrGlyphs.V_E, false, " ").textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.S_CARRIER),
                FhltrComposer.composeKey(FhltrGlyphs.V_O, false, String.valueOf((char) FhltrGlyphs.V_E)).textToCommit);

        // Floating marks for standalone a and i
        assertEquals(String.valueOf((char) FhltrGlyphs.V_A),
                FhltrComposer.composeKey(FhltrGlyphs.V_A, false, "").textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.V_I),
                FhltrComposer.composeKey(FhltrGlyphs.V_I, false, "").textToCommit);
    }

    @Test
    public void shiftOverridesSmartVowelContext() {
        String afterB = String.valueOf((char) FhltrGlyphs.C_B);

        // Shift after consonant forces standalone full form for u/e/o
        assertEquals(String.valueOf((char) FhltrGlyphs.S_U_INIT),
                FhltrComposer.composeKey(FhltrGlyphs.V_U, true, afterB).textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.S_E_FULL),
                FhltrComposer.composeKey(FhltrGlyphs.V_E, true, afterB).textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.S_CARRIER),
                FhltrComposer.composeKey(FhltrGlyphs.V_O, true, afterB).textToCommit);

        // Shift at word start forces combining form for u/e/o and carrier+mark for a/i
        assertEquals(String.valueOf((char) FhltrGlyphs.V_U),
                FhltrComposer.composeKey(FhltrGlyphs.V_U, true, "").textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.V_E),
                FhltrComposer.composeKey(FhltrGlyphs.V_E, true, "").textToCommit);
        assertEquals(String.valueOf((char) FhltrGlyphs.V_O),
                FhltrComposer.composeKey(FhltrGlyphs.V_O, true, "").textToCommit);
        assertEquals(new String(new char[]{(char) FhltrGlyphs.S_CARRIER, (char) FhltrGlyphs.V_A}),
                FhltrComposer.composeKey(FhltrGlyphs.V_A, true, "").textToCommit);
        assertEquals(new String(new char[]{(char) FhltrGlyphs.S_CARRIER, (char) FhltrGlyphs.V_I}),
                FhltrComposer.composeKey(FhltrGlyphs.V_I, true, "").textToCommit);
    }
}
