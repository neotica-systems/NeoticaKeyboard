package id.neotica.keyboard.input;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class EmojiSkinToneSupportTest {

    @Test
    public void supportedOnAndroid7AndNewer() {
        assertTrue(EmojiSkinToneSupport.isSupportedFor(24, false));
        assertTrue(EmojiSkinToneSupport.isSupportedFor(34, false));
    }

    @Test
    public void supportedOnNeoticaOsWithEmojiSequencesBelowApi24() {
        assertTrue(EmojiSkinToneSupport.isSupportedFor(23, true));
        assertTrue(EmojiSkinToneSupport.isSupportedFor(4, true));
        assertTrue(EmojiSkinToneSupport.isSupportedFor(8, true));
    }

    @Test
    public void unsupportedOnLegacyAndroidWithoutSequenceEngine() {
        assertFalse(EmojiSkinToneSupport.isSupportedFor(23, false));
        assertFalse(EmojiSkinToneSupport.isSupportedFor(8, false));
        assertFalse(EmojiSkinToneSupport.isSupportedFor(4, false));
    }
}
