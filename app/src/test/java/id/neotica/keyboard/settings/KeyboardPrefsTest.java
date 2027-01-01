package id.neotica.keyboard.settings;

import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

public class KeyboardPrefsTest {

    @Test
    public void pushRecentEmojiPrependsDeduplicatesAndCaps() {
        int[] initial = {0x1F600, 0x1F44D, 0x2764};
        int[] updated = KeyboardPrefs.pushRecentEmoji(initial, 0x1F44D, 3);
        assertArrayEquals(new int[]{0x1F44D, 0x1F600, 0x2764}, updated);

        int[] capped = KeyboardPrefs.pushRecentEmoji(updated, 0x1FAEA, 3);
        assertArrayEquals(new int[]{0x1FAEA, 0x1F44D, 0x1F600}, capped);
    }

    @Test
    public void serializeAndParseRoundTripIgnoresMalformedTokens() {
        int[] original = {0x1F600, 0x2764, 0x1FAEA};
        String encoded = KeyboardPrefs.serializeRecentEmojis(original);
        assertEquals("1F600,2764,1FAEA", encoded);
        assertArrayEquals(original, KeyboardPrefs.parseRecentEmojis(encoded));

        assertArrayEquals(
                new int[]{0x1F600, 0x2764},
                KeyboardPrefs.parseRecentEmojis("1F600, nothex, , 2764, 1F600"));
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
