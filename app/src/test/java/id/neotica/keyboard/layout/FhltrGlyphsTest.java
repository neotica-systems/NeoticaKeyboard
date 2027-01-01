package id.neotica.keyboard.layout;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class FhltrGlyphsTest {

    @Test
    public void all34CanonicalGlyphsHaveValidStrokesAndClassification() {
        int count = 0;
        for (int cp = FhltrGlyphs.PUA_START; cp <= FhltrGlyphs.PUA_END; cp++) {
            if (FhltrGlyphs.isFhltrCodePoint(cp)) {
                count++;
                byte[][] strokes = FhltrGlyphs.getStrokes(cp);
                assertNotNull("Missing strokes for U+" + Integer.toHexString(cp), strokes);
                assertTrue(strokes.length > 0);
                for (int s = 0; s < strokes.length; s++) {
                    assertTrue(strokes[s].length >= 4);
                    assertEquals(0, strokes[s].length % 2);
                }
            }
        }
        assertEquals(34, count);

        // Combining vowels are the five PUA vowel diacritics
        assertTrue(FhltrGlyphs.isCombiningVowel(FhltrGlyphs.V_A));
        assertTrue(FhltrGlyphs.isCombiningVowel(FhltrGlyphs.V_E));
        assertTrue(FhltrGlyphs.isCombiningVowel(FhltrGlyphs.V_I));
        assertTrue(FhltrGlyphs.isCombiningVowel(FhltrGlyphs.V_O));
        assertTrue(FhltrGlyphs.isCombiningVowel(FhltrGlyphs.V_U));

        // Full-size word-initial vowel glyphs are not combining marks
        assertFalse(FhltrGlyphs.isCombiningVowel(FhltrGlyphs.S_A_INIT));
        assertFalse(FhltrGlyphs.isCombiningVowel(FhltrGlyphs.S_I_INIT));
        assertFalse(FhltrGlyphs.isCombiningVowel(FhltrGlyphs.S_U_INIT));
        assertFalse(FhltrGlyphs.isCombiningVowel(FhltrGlyphs.S_E_INIT));
        assertFalse(FhltrGlyphs.isCombiningVowel(FhltrGlyphs.S_O_INIT));

        assertTrue(FhltrGlyphs.isConsonantBase(FhltrGlyphs.C_B));
        assertTrue(FhltrGlyphs.isConsonantBase(FhltrGlyphs.C_NG));
        assertFalse(FhltrGlyphs.isConsonantBase(FhltrGlyphs.V_A));
        assertFalse(FhltrGlyphs.isConsonantBase(FhltrGlyphs.P_PERIOD));
        assertFalse(FhltrGlyphs.isConsonantBase(FhltrGlyphs.S_A_INIT));
        assertFalse(FhltrGlyphs.isConsonantBase(FhltrGlyphs.S_I_INIT));
        assertFalse(FhltrGlyphs.isConsonantBase(FhltrGlyphs.S_U_INIT));
        assertFalse(FhltrGlyphs.isConsonantBase(FhltrGlyphs.S_E_INIT));
        assertFalse(FhltrGlyphs.isConsonantBase(FhltrGlyphs.S_O_INIT));

        assertTrue(FhltrGlyphs.isInitialVowel(FhltrGlyphs.S_A_INIT));
        assertTrue(FhltrGlyphs.isInitialVowel(FhltrGlyphs.S_I_INIT));
        assertTrue(FhltrGlyphs.isInitialVowel(FhltrGlyphs.S_U_INIT));
        assertTrue(FhltrGlyphs.isInitialVowel(FhltrGlyphs.S_E_INIT));
        assertTrue(FhltrGlyphs.isInitialVowel(FhltrGlyphs.S_O_INIT));
        assertFalse(FhltrGlyphs.isInitialVowel(FhltrGlyphs.V_A));
        assertFalse(FhltrGlyphs.isInitialVowel(FhltrGlyphs.C_B));

        // v0.2.0 codepoints
        assertEquals(0xE037, FhltrGlyphs.S_A_INIT);
        assertEquals(0xE038, FhltrGlyphs.S_I_INIT);
        assertEquals(0xE035, FhltrGlyphs.S_U_INIT);
        assertEquals(0xE036, FhltrGlyphs.S_E_INIT);
        assertEquals(0xE000, FhltrGlyphs.S_O_INIT);
    }
}
