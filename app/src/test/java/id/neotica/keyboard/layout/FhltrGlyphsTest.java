package id.neotica.keyboard.layout;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class FhltrGlyphsTest {

    @Test
    public void all32CanonicalGlyphsHaveValidStrokesAndClassification() {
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
        assertEquals(32, count);

        // Verify combining vowels vs consonant bases
        assertTrue(FhltrGlyphs.isCombiningVowel(FhltrGlyphs.V_A));
        assertTrue(FhltrGlyphs.isCombiningVowel(FhltrGlyphs.V_E));
        assertTrue(FhltrGlyphs.isCombiningVowel(FhltrGlyphs.V_I));
        assertTrue(FhltrGlyphs.isCombiningVowel(FhltrGlyphs.V_O));
        assertTrue(FhltrGlyphs.isCombiningVowel(FhltrGlyphs.V_U));
        assertFalse(FhltrGlyphs.isCombiningVowel(FhltrGlyphs.S_U_INIT));
        assertFalse(FhltrGlyphs.isCombiningVowel(FhltrGlyphs.S_E_FULL));
        assertFalse(FhltrGlyphs.isCombiningVowel(FhltrGlyphs.S_CARRIER));

        assertTrue(FhltrGlyphs.isConsonantBase(FhltrGlyphs.C_B));
        assertTrue(FhltrGlyphs.isConsonantBase(FhltrGlyphs.C_NG));
        assertTrue(FhltrGlyphs.isConsonantBase(FhltrGlyphs.S_CARRIER));
        assertFalse(FhltrGlyphs.isConsonantBase(FhltrGlyphs.V_A));
        assertFalse(FhltrGlyphs.isConsonantBase(FhltrGlyphs.P_PERIOD));
    }
}
