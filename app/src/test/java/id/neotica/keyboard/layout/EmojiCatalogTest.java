package id.neotica.keyboard.layout;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class EmojiCatalogTest {

    @Test
    public void allStaticCategoriesArePopulatedAndValidSingleCodepoints() {
        assertEquals(EmojiCatalog.CATEGORY_COUNT, EmojiCatalog.CATEGORY_NAMES.length);
        assertEquals(EmojiCatalog.CATEGORY_COUNT, EmojiCatalog.CATEGORY_ICON_CODEPOINTS.length);
        assertTrue(EmojiCatalog.getTotalStaticCount() >= 1000);

        for (int cat = 1; cat < EmojiCatalog.CATEGORY_COUNT; cat++) {
            int[] cps = EmojiCatalog.getStaticCategory(cat);
            assertTrue("Category " + cat + " is empty", cps.length > 0);
            for (int i = 0; i < cps.length; i++) {
                assertValidSingleEmojiCodePoint(cps[i]);
            }
        }
        for (int i = 0; i < EmojiCatalog.CATEGORY_ICON_CODEPOINTS.length; i++) {
            assertValidSingleEmojiCodePoint(EmojiCatalog.CATEGORY_ICON_CODEPOINTS[i]);
        }
    }

    @Test
    public void includesEmoji17CodepointsAndEncodesSurrogatePairs() {
        assertTrue(contains(EmojiCatalog.SMILEYS, 0x1FAEA)); // Distorted Face (Emoji 17.0)
        assertTrue(contains(EmojiCatalog.SMILEYS, 0x1FAEF)); // Fight Cloud (Emoji 17.0)
        assertTrue(contains(EmojiCatalog.PEOPLE, 0x1FAC8));  // Hairy Creature (Emoji 17.0)

        String distorted = EmojiCatalog.toEmojiString(0x1FAEA);
        assertEquals(2, distorted.length());
        assertTrue(Character.isHighSurrogate(distorted.charAt(0)));
        assertTrue(Character.isLowSurrogate(distorted.charAt(1)));
    }

    private static boolean contains(int[] arr, int target) {
        for (int i = 0; i < arr.length; i++) {
            if (arr[i] == target) {
                return true;
            }
        }
        return false;
    }

    private static void assertValidSingleEmojiCodePoint(int cp) {
        assertTrue("Invalid codepoint " + Integer.toHexString(cp), Character.isValidCodePoint(cp));
        assertFalse("ZWJ must not appear in catalog", cp == 0x200D);
        assertFalse("VS15 must not appear in catalog", cp == 0xFE0E);
        assertFalse("VS16 must not appear in catalog", cp == 0xFE0F);
        assertFalse("Regional indicator must not appear", cp >= 0x1F1E6 && cp <= 0x1F1FF);
        assertFalse("Skin tone modifier must not appear", cp >= 0x1F3FB && cp <= 0x1F3FF);
        assertFalse("PUA codepoint must not appear", cp >= 0xE000 && cp <= 0xF8FF);
        assertFalse("Surrogate codepoint must not appear", cp >= 0xD800 && cp <= 0xDFFF);
    }
}
