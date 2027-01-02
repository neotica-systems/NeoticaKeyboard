package id.neotica.keyboard.layout;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class EmojiSkinTonesTest {

    @Test
    public void recognizesAllToneCapableBasesFromCatalog() {
        assertTrue(EmojiSkinTones.supportsSkinTones(0x1F44D)); // 👍
        assertTrue(EmojiSkinTones.supportsSkinTones(0x261D)); // ☝
        assertTrue(EmojiSkinTones.supportsSkinTones(0x1FAF6)); // heart hands
        assertTrue(EmojiSkinTones.supportsSkinTones(0x1FAF9)); // Emoji 18 base
        assertTrue(EmojiSkinTones.supportsSkinTones(0x1FAFA)); // Emoji 18 base
        assertFalse(EmojiSkinTones.supportsSkinTones(0x1F600)); // 😀
        assertEquals(135, EmojiSkinTones.baseCount());
        assertEquals(6, EmojiSkinTones.TONE_COUNT);
    }

    @Test
    public void buildsVariantsAsBasePlusFitzpatrickModifier() {
        String base = new String(Character.toChars(0x1F44D));
        assertEquals(base, EmojiSkinTones.getEmoji(0x1F44D, 0));
        for (int tone = 1; tone <= 5; tone++) {
            String variant = EmojiSkinTones.getEmoji(0x1F44D, tone);
            assertEquals(base + new String(Character.toChars(EmojiSkinTones.SKIN_TONE_MODIFIERS[tone - 1])),
                    variant);
            assertEquals(4, variant.length());
        }
        assertEquals(new String(Character.toChars(0x1F44D))
                        + new String(Character.toChars(0x1F3FB)),
                EmojiSkinTones.getEmoji(0x1F44D, 1));
        assertEquals(new String(Character.toChars(0x1F44D))
                        + new String(Character.toChars(0x1F3FF)),
                EmojiSkinTones.getEmoji(0x1F44D, 5));

        // BMP base (☝ U+261D) yields 3 UTF-16 code units.
        String pointing = EmojiSkinTones.getEmoji(0x261D, 3);
        assertEquals("\u261D" + new String(Character.toChars(0x1F3FD)), pointing);
        assertEquals(3, pointing.length());
    }

    @Test
    public void handlesVs16BaseAndRejectsSequences() {
        String handWithVs16 = "\uD83D\uDD90\uFE0F"; // 🖐️
        assertTrue(EmojiSkinTones.supportsSkinTones(handWithVs16));
        assertEquals(handWithVs16, EmojiSkinTones.getEmoji(handWithVs16, 0));
        // Toned variant drops VS16, matching NeoticaEmoji catalog sequences.
        String toned = EmojiSkinTones.getEmoji(handWithVs16, 3);
        assertEquals("\uD83D\uDD90\uD83C\uDFFD", toned);
        assertEquals(4, toned.length());

        // ZWJ, flags, keycaps and non-tone single emojis are never tone-capable.
        String technologist = "\uD83D\uDC69\u200D\uD83D\uDCBB";
        assertFalse(EmojiSkinTones.supportsSkinTones(technologist));
        assertEquals(technologist, EmojiSkinTones.getEmoji(technologist, 4));
        String flag = "\uD83C\uDDEE\uD83C\uDDE9";
        assertFalse(EmojiSkinTones.supportsSkinTones(flag));
        assertEquals(flag, EmojiSkinTones.getEmoji(flag, 2));
        String keycap = "1\uFE0F\u20E3";
        assertFalse(EmojiSkinTones.supportsSkinTones(keycap));
        assertFalse(EmojiSkinTones.supportsSkinTones("\uD83D\uDE00"));
        assertFalse(EmojiSkinTones.supportsSkinTones(""));
        assertFalse(EmojiSkinTones.supportsSkinTones((String) null));
    }

    @Test
    public void nonToneBaseIgnoresToneAndToneClamps() {
        String grinning = new String(Character.toChars(0x1F600));
        assertEquals(grinning, EmojiSkinTones.getEmoji(0x1F600, 4));

        String base = new String(Character.toChars(0x1F44D));
        assertEquals(base, EmojiSkinTones.getEmoji(0x1F44D, -1));
        assertEquals(base + new String(Character.toChars(0x1F3FF)),
                EmojiSkinTones.getEmoji(0x1F44D, 99));
        assertEquals(0, EmojiSkinTones.getModifierCodePoint(0));
        assertEquals(0x1F3FC, EmojiSkinTones.getModifierCodePoint(2));
        assertEquals(0, EmojiSkinTones.getModifierCodePoint(9));
        assertEquals(0, EmojiSkinTones.clampTone(-5));
        assertEquals(5, EmojiSkinTones.clampTone(42));
        assertEquals(4, EmojiSkinTones.clampTone(4));
    }
}
