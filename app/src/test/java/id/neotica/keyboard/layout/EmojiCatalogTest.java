package id.neotica.keyboard.layout;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class EmojiCatalogTest {

    @Test
    public void fullCatalogIsPopulatedWithFlagsAndValidStrings() {
        assertEquals(EmojiCatalog.FULL_CATEGORY_COUNT, EmojiCatalog.CATEGORY_NAMES.length);
        assertEquals(EmojiCatalog.FULL_CATEGORY_COUNT,
                EmojiCatalog.getCategoryIcons(true).length);
        assertEquals(EmojiCatalog.LEGACY_CATEGORY_COUNT,
                EmojiCatalog.getCategoryIcons(false).length);
        assertTrue(EmojiCatalog.getTotalStaticCount(true) >= 1900);
        assertEquals(1923, EmojiCatalog.getTotalStaticCount(true));

        for (int cat = 1; cat < EmojiCatalog.FULL_CATEGORY_COUNT; cat++) {
            String[] entries = EmojiCatalog.getCategoryEmojis(cat, true);
            assertTrue("Category " + cat + " is empty", entries.length > 0);
            for (int i = 0; i < entries.length; i++) {
                assertValidEmojiString(entries[i]);
            }
        }
        String[] icons = EmojiCatalog.getCategoryIcons(true);
        for (int i = 0; i < icons.length; i++) {
            assertValidEmojiString(icons[i]);
            assertEquals("Category icon must be one codepoint: " + icons[i], 1,
                    icons[i].codePointCount(0, icons[i].length()));
        }
    }

    @Test
    public void fullCatalogIncludesEmoji18AndMultiCodepointSequences() {
        // Emoji 18.0 additions kept from the legacy catalog.
        assertTrue(containsCodePoint(EmojiCatalog.getCategoryEmojis(EmojiCatalog.CATEGORY_SMILEYS, true), 0x1FAEA));
        assertTrue(containsCodePoint(EmojiCatalog.getCategoryEmojis(EmojiCatalog.CATEGORY_SMILEYS, true), 0x1FAEF));
        assertTrue(containsCodePoint(EmojiCatalog.getCategoryEmojis(EmojiCatalog.CATEGORY_PEOPLE, true), 0x1FAC8));

        // Flags: Indonesia, plus 270 total flag entries.
        String[] flags = EmojiCatalog.getCategoryEmojis(EmojiCatalog.CATEGORY_FLAGS, true);
        assertEquals(270, flags.length);
        assertTrue(contains(flags, "\uD83C\uDDEE\uD83C\uDDE9"));

        // ZWJ sequence (woman technologist), keycap (1) and VS16 presentation (☺️).
        String[] people = EmojiCatalog.getCategoryEmojis(EmojiCatalog.CATEGORY_PEOPLE, true);
        assertTrue(contains(people, "\uD83D\uDC69\u200D\uD83D\uDCBB"));
        String[] symbols = EmojiCatalog.getCategoryEmojis(EmojiCatalog.CATEGORY_SYMBOLS, true);
        assertTrue(contains(symbols, "1\uFE0F\u20E3"));
        String[] smileys = EmojiCatalog.getCategoryEmojis(EmojiCatalog.CATEGORY_SMILEYS, true);
        assertTrue(contains(smileys, "\u263A\uFE0F"));
    }

    @Test
    public void legacyCatalogFallbackStaysSingleCodepointAndHidesFlags() {
        assertEquals(9, EmojiCatalog.getCategoryCount(false));
        assertEquals(0, EmojiCatalog.getCategoryEmojis(EmojiCatalog.CATEGORY_FLAGS, false).length);
        assertTrue(EmojiCatalog.getTotalStaticCount(false) >= 1000);

        for (int cat = 1; cat < EmojiCatalog.LEGACY_CATEGORY_COUNT; cat++) {
            String[] entries = EmojiCatalog.getCategoryEmojis(cat, false);
            assertTrue("Legacy category " + cat + " is empty", entries.length > 0);
            for (int i = 0; i < entries.length; i++) {
                String emoji = entries[i];
                assertEquals("Legacy entry must be a single codepoint: " + emoji,
                        1, emoji.codePointCount(0, emoji.length()));
            }
        }
    }

    @Test
    public void convertsSingleCodepointToSurrogatePairString() {
        String distorted = EmojiCatalog.toEmojiString(0x1FAEA);
        assertEquals(2, distorted.length());
        assertTrue(Character.isHighSurrogate(distorted.charAt(0)));
        assertTrue(Character.isLowSurrogate(distorted.charAt(1)));
    }

    private static boolean contains(String[] arr, String target) {
        for (int i = 0; i < arr.length; i++) {
            if (target.equals(arr[i])) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsCodePoint(String[] arr, int target) {
        for (int i = 0; i < arr.length; i++) {
            if (arr[i] != null && arr[i].codePointCount(0, arr[i].length()) == 1
                    && arr[i].codePointAt(0) == target) {
                return true;
            }
        }
        return false;
    }

    private static void assertValidEmojiString(String emoji) {
        assertTrue("Empty emoji string", emoji != null && emoji.length() > 0);
        int i = 0;
        while (i < emoji.length()) {
            char c = emoji.charAt(i);
            if (Character.isHighSurrogate(c)) {
                assertTrue("Unpaired high surrogate in " + emoji,
                        i + 1 < emoji.length() && Character.isLowSurrogate(emoji.charAt(i + 1)));
                i += 2;
            } else {
                assertFalse("Unpaired low surrogate in " + emoji, Character.isLowSurrogate(c));
                i++;
            }
        }
    }
}
