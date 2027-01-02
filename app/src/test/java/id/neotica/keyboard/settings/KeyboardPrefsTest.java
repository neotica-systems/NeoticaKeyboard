package id.neotica.keyboard.settings;

import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

public class KeyboardPrefsTest {

    private static final String GRINNING = new String(Character.toChars(0x1F600));
    private static final String THUMBS_UP = new String(Character.toChars(0x1F44D));
    private static final String HEART = new String(Character.toChars(0x2764));
    private static final String DISTORTED = new String(Character.toChars(0x1FAEA));
    private static final String FLAG_ID = "\uD83C\uDDEE\uD83C\uDDE9";
    private static final String TECHNOLOGIST = "\uD83D\uDC69\u200D\uD83D\uDCBB";

    @Test
    public void pushRecentEmojiPrependsDeduplicatesAndCaps() {
        String[] initial = {GRINNING, THUMBS_UP, HEART};
        String[] updated = KeyboardPrefs.pushRecentEmoji(initial, THUMBS_UP, 3);
        assertArrayEquals(new String[]{THUMBS_UP, GRINNING, HEART}, updated);

        String[] capped = KeyboardPrefs.pushRecentEmoji(updated, DISTORTED, 3);
        assertArrayEquals(new String[]{DISTORTED, THUMBS_UP, GRINNING}, capped);
    }

    @Test
    public void serializeAndParseRoundTripSupportsMultiCodepointEmojis() {
        String[] original = {GRINNING, HEART, DISTORTED};
        String encoded = KeyboardPrefs.serializeRecentEmojis(original);
        assertEquals("1F600;2764;1FAEA", encoded);
        assertArrayEquals(original, KeyboardPrefs.parseRecentEmojis(encoded));

        String[] sequences = {FLAG_ID, TECHNOLOGIST};
        String sequenceEncoded = KeyboardPrefs.serializeRecentEmojis(sequences);
        assertEquals("1F1EE,1F1E9;1F469,200D,1F4BB", sequenceEncoded);
        assertArrayEquals(sequences, KeyboardPrefs.parseRecentEmojis(sequenceEncoded));
    }

    @Test
    public void parseRecentEmojisIgnoresMalformedAndDuplicateEntries() {
        String[] parsed = KeyboardPrefs.parseRecentEmojis(
                "1F600; nothex; ; 1F600; 2764; D800; 0");
        assertArrayEquals(new String[]{GRINNING, HEART}, parsed);
        assertArrayEquals(new String[0], KeyboardPrefs.parseRecentEmojis(""));
        assertArrayEquals(new String[0], KeyboardPrefs.parseRecentEmojis(null));
    }

    @Test
    public void migratesLegacySingleCodepointRecents() {
        String[] migrated = KeyboardPrefs.migrateLegacyRecentEmojis(
                "1F600,2764, nothex, , 1F600, 1FAEA");
        assertArrayEquals(new String[]{GRINNING, HEART, DISTORTED}, migrated);
        assertArrayEquals(new String[0], KeyboardPrefs.migrateLegacyRecentEmojis(""));
    }

    @Test
    public void clampsLongPressDelayToSupportedRange() {
        assertEquals(KeyboardPrefs.MIN_LONG_PRESS_DELAY_MS,
                KeyboardPrefs.clampLongPressDelayMs(10));
        assertEquals(KeyboardPrefs.MAX_LONG_PRESS_DELAY_MS,
                KeyboardPrefs.clampLongPressDelayMs(2000));
        assertEquals(380, KeyboardPrefs.clampLongPressDelayMs(
                KeyboardPrefs.DEFAULT_LONG_PRESS_DELAY_MS));
        assertEquals(250, KeyboardPrefs.clampLongPressDelayMs(250));
    }

    @Test
    public void clampsEmojiSkinToneToSupportedRange() {
        assertEquals(KeyboardPrefs.MIN_EMOJI_SKIN_TONE, KeyboardPrefs.clampEmojiSkinTone(-3));
        assertEquals(KeyboardPrefs.MAX_EMOJI_SKIN_TONE, KeyboardPrefs.clampEmojiSkinTone(99));
        assertEquals(KeyboardPrefs.DEFAULT_EMOJI_SKIN_TONE,
                KeyboardPrefs.clampEmojiSkinTone(KeyboardPrefs.DEFAULT_EMOJI_SKIN_TONE));
        assertEquals(3, KeyboardPrefs.clampEmojiSkinTone(3));
    }
}
