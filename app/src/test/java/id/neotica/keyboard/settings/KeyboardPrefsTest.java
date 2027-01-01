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
    public void clampsVibrateDurationToSupportedRange() {
        assertEquals(KeyboardPrefs.MIN_VIBRATE_MS, KeyboardPrefs.clampVibrateDuration(0));
        assertEquals(KeyboardPrefs.MAX_VIBRATE_MS, KeyboardPrefs.clampVibrateDuration(999));
        assertEquals(35, KeyboardPrefs.clampVibrateDuration(35));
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
}
