package id.neotica.keyboard.layout;

import android.text.InputType;
import android.view.inputmethod.EditorInfo;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import id.neotica.keyboard.layout.KeyboardLayouts.KeyRow;
import id.neotica.keyboard.layout.KeyboardLayouts.KeySpec;
import id.neotica.keyboard.layout.KeyboardLayouts.KeyboardSpec;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class KeyboardLayoutsTest {

    @Test
    public void resolvesModeFromInputType() {
        assertEquals(KeyboardLayouts.MODE_QWERTY,
                KeyboardLayouts.resolveModeForInputType(InputType.TYPE_CLASS_TEXT));
        assertEquals(KeyboardLayouts.MODE_NUMBER,
                KeyboardLayouts.resolveModeForInputType(InputType.TYPE_CLASS_NUMBER));
        assertEquals(KeyboardLayouts.MODE_NUMBER,
                KeyboardLayouts.resolveModeForInputType(InputType.TYPE_CLASS_DATETIME));
        assertEquals(KeyboardLayouts.MODE_PHONE,
                KeyboardLayouts.resolveModeForInputType(InputType.TYPE_CLASS_PHONE));
    }

    @Test
    public void resolvesEmailAndUrlVariants() {
        assertEquals(KeyboardLayouts.VARIANT_EMAIL,
                KeyboardLayouts.resolveVariantForInputType(
                        InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS));
        assertEquals(KeyboardLayouts.VARIANT_EMAIL,
                KeyboardLayouts.resolveVariantForInputType(InputType.TYPE_CLASS_TEXT | 0x000000d0));
        assertEquals(KeyboardLayouts.VARIANT_URL,
                KeyboardLayouts.resolveVariantForInputType(
                        InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI));
        assertEquals(KeyboardLayouts.VARIANT_NORMAL,
                KeyboardLayouts.resolveVariantForInputType(InputType.TYPE_CLASS_TEXT));
    }

    @Test
    public void resolvesEnterLabelAndAction() {
        assertEquals("Go", KeyboardLayouts.resolveEnterLabel(EditorInfo.IME_ACTION_GO));
        assertEquals("Search", KeyboardLayouts.resolveEnterLabel(EditorInfo.IME_ACTION_SEARCH));
        assertEquals("Send", KeyboardLayouts.resolveEnterLabel(EditorInfo.IME_ACTION_SEND));
        assertEquals("Next", KeyboardLayouts.resolveEnterLabel(EditorInfo.IME_ACTION_NEXT));
        assertEquals("Done", KeyboardLayouts.resolveEnterLabel(EditorInfo.IME_ACTION_DONE));
        assertEquals("\u21B5", KeyboardLayouts.resolveEnterLabel(EditorInfo.IME_ACTION_NONE));
        assertEquals("\u21B5", KeyboardLayouts.resolveEnterLabel(
                EditorInfo.IME_ACTION_SEND | EditorInfo.IME_FLAG_NO_ENTER_ACTION));
        assertEquals(EditorInfo.IME_ACTION_NONE, KeyboardLayouts.resolveEnterAction(
                EditorInfo.IME_ACTION_SEND | EditorInfo.IME_FLAG_NO_ENTER_ACTION));
    }

    @Test
    public void symbolsPage2ContainsNeoticaModernCurrencies() {
        KeyboardSpec spec = KeyboardLayouts.build(
                KeyboardLayouts.MODE_SYMBOLS_2, KeyboardLayouts.VARIANT_NORMAL, "\u21B5");
        Set<String> labels = collectLabels(spec);
        String[] currencies = {"\u20B9", "\u20BF", "\u20BD", "\u20BA", "\u20AC", "\u00A3", "\u00A5", "\u00A2"};
        for (int i = 0; i < currencies.length; i++) {
            assertTrue("Missing currency " + currencies[i], labels.contains(currencies[i]));
        }
    }

    @Test
    public void qwertyTopRowHasDigitHintsAndAccentedPopups() {
        KeyboardSpec spec = KeyboardLayouts.build(
                KeyboardLayouts.MODE_QWERTY, KeyboardLayouts.VARIANT_NORMAL, "\u21B5");
        KeyRow topRow = spec.rows[0];
        assertEquals(10, topRow.keys.length);
        String expectedDigits = "1234567890";
        for (int i = 0; i < 10; i++) {
            assertEquals(String.valueOf(expectedDigits.charAt(i)), topRow.keys[i].symbolHint);
            assertEquals(null, topRow.keys[i].hint);
            assertNotNull(topRow.keys[i].popups);
            assertTrue(topRow.keys[i].popups.length >= 1);
        }

        // Verify email & URL bottom rows include .com and @ / /
        Set<String> emailLabels = collectLabels(KeyboardLayouts.build(
                KeyboardLayouts.MODE_QWERTY, KeyboardLayouts.VARIANT_EMAIL, "Send"));
        assertTrue(emailLabels.contains("@"));
        assertTrue(emailLabels.contains(".com"));

        Set<String> urlLabels = collectLabels(KeyboardLayouts.build(
                KeyboardLayouts.MODE_QWERTY, KeyboardLayouts.VARIANT_URL, "Go"));
        assertTrue(urlLabels.contains("/"));
        assertTrue(urlLabels.contains(".com"));
    }

    @Test
    public void fhltrLayoutHasQwertyMappingAndScriptToggle() {
        Set<String> qwertyWithFhltr = collectLabels(KeyboardLayouts.build(
                KeyboardLayouts.MODE_QWERTY, KeyboardLayouts.VARIANT_NORMAL, "\u21B5", true));
        assertTrue(qwertyWithFhltr.contains("FH"));

        Set<String> qwertyWithoutFhltr = collectLabels(KeyboardLayouts.build(
                KeyboardLayouts.MODE_QWERTY, KeyboardLayouts.VARIANT_NORMAL, "\u21B5", false));
        assertTrue(!qwertyWithoutFhltr.contains("FH"));

        KeyboardSpec fhltr = KeyboardLayouts.build(
                KeyboardLayouts.MODE_FHLTR, KeyboardLayouts.VARIANT_NORMAL, "\u21B5", true);
        assertEquals(KeyboardLayouts.MODE_FHLTR, fhltr.mode);
        assertEquals(4, fhltr.rows.length);
        assertEquals(10, fhltr.rows[0].keys.length);
        assertEquals(9, fhltr.rows[1].keys.length);

        Set<String> fhltrLabels = collectLabels(fhltr);
        assertTrue(fhltrLabels.contains("EN"));
        assertTrue(fhltrLabels.contains(String.valueOf((char) FhltrGlyphs.C_B)));
        assertTrue(fhltrLabels.contains(String.valueOf((char) FhltrGlyphs.V_A)));
        assertTrue(fhltrLabels.contains(String.valueOf((char) FhltrGlyphs.P_PERIOD)));
        assertTrue(fhltrLabels.contains(String.valueOf((char) FhltrGlyphs.P_COMMA)));
    }

    @Test
    public void gboardSymbolPlacementOnQwertyLetterRows() {
        KeyboardSpec spec = KeyboardLayouts.build(
                KeyboardLayouts.MODE_QWERTY, KeyboardLayouts.VARIANT_NORMAL, "\u21B5");
        String[] row2 = {"@", "#", "$", "_", "&", "-", "+", "(", ")"};
        String[] row2Letters = {"a", "s", "d", "f", "g", "h", "j", "k", "l"};
        assertEquals(row2.length, spec.rows[1].keys.length);
        for (int i = 0; i < row2.length; i++) {
            KeySpec key = spec.rows[1].keys[i];
            assertEquals(row2Letters[i], key.label);
            assertEquals(row2[i], key.symbolHint);
            assertNull(key.hint);
            assertFalse(key.hintOnLeft);
            assertNotNull(key.popups);
            assertEquals(row2[i], key.popups[0]);
        }

        String[] row3 = {"*", "\"", "'", ":", ";", "!", "?"};
        String[] row3Letters = {"z", "x", "c", "v", "b", "n", "m"};
        // Row 3 has Shift at index 0 and Delete at the last index.
        assertEquals(row3.length + 2, spec.rows[2].keys.length);
        for (int i = 0; i < row3.length; i++) {
            KeySpec key = spec.rows[2].keys[i + 1];
            assertEquals(row3Letters[i], key.label);
            assertEquals(row3[i], key.symbolHint);
            assertNull(key.hint);
            assertNotNull(key.popups);
            assertEquals(row3[i], key.popups[0]);
        }

        // Existing accented variants follow the symbol.
        KeySpec a = spec.rows[1].keys[0];
        assertTrue(contains(a.popups, "\u00E1"));
        KeySpec s = spec.rows[1].keys[1];
        assertTrue(contains(s.popups, "\u00DF"));
        KeySpec c = spec.rows[2].keys[3];
        assertTrue(contains(c.popups, "\u00E7"));
        KeySpec n = spec.rows[2].keys[6];
        assertTrue(contains(n.popups, "\u00F1"));
        KeySpec z = spec.rows[2].keys[1];
        assertTrue(contains(z.popups, "\u017E"));
        KeySpec e = spec.rows[0].keys[2];
        assertEquals("3", e.symbolHint);
        assertEquals("3", e.popups[0]);
        assertTrue(contains(e.popups, "\u00E9"));
    }

    @Test
    public void fhltrKeysGetGboardSymbolHintsAndTopLeftLatinHints() {
        KeyboardSpec fhltr = KeyboardLayouts.build(
                KeyboardLayouts.MODE_FHLTR, KeyboardLayouts.VARIANT_NORMAL, "\u21B5");
        KeySpec q = fhltr.rows[0].keys[0];
        assertEquals("q", q.hint);
        assertTrue(q.hintOnLeft);
        assertEquals("1", q.symbolHint);
        assertEquals("1", q.popups[0]);

        KeySpec a = fhltr.rows[1].keys[0];
        assertEquals("a", a.hint);
        assertTrue(a.hintOnLeft);
        assertEquals("@", a.symbolHint);
        assertEquals("@", a.popups[0]);

        KeySpec g = fhltr.rows[1].keys[4];
        assertEquals("&", g.symbolHint);
        assertEquals("&", g.popups[0]);
        assertEquals(2, g.popups.length);

        String[] row3 = {"*", "\"", "'", ":", ";", "!", "?"};
        for (int i = 0; i < row3.length; i++) {
            KeySpec key = fhltr.rows[2].keys[i + 1];
            assertEquals(row3[i], key.symbolHint);
            assertEquals(row3[i], key.popups[0]);
        }

        // Latin hints can be disabled independently while symbol hints remain.
        KeyboardSpec noLatin = KeyboardLayouts.build(
                KeyboardLayouts.MODE_FHLTR, KeyboardLayouts.VARIANT_NORMAL, "\u21B5",
                true, true, false, false);
        assertNull(noLatin.rows[0].keys[0].hint);
        assertTrue(noLatin.rows[0].keys[0].hintOnLeft);
        assertEquals("1", noLatin.rows[0].keys[0].symbolHint);
        assertNull(noLatin.rows[1].keys[0].hint);
        assertEquals("@", noLatin.rows[1].keys[0].symbolHint);
    }

    @Test
    public void emojiCommaCombinedKeyAcrossLayouts() {
        KeyboardSpec[] specs = new KeyboardSpec[]{
                KeyboardLayouts.build(KeyboardLayouts.MODE_QWERTY, KeyboardLayouts.VARIANT_NORMAL, "\u21B5", true),
                KeyboardLayouts.build(KeyboardLayouts.MODE_QWERTY, KeyboardLayouts.VARIANT_NORMAL, "\u21B5", false),
                KeyboardLayouts.build(KeyboardLayouts.MODE_FHLTR, KeyboardLayouts.VARIANT_NORMAL, "\u21B5", true),
                KeyboardLayouts.build(KeyboardLayouts.MODE_SYMBOLS_1, KeyboardLayouts.VARIANT_NORMAL, "\u21B5", true),
        };
        for (int i = 0; i < specs.length; i++) {
            assertNull("No standalone emoji key in mode " + specs[i].mode,
                    findByCode(specs[i], KeyboardLayouts.KEYCODE_EMOJI));
            KeySpec combined = findEmojiComma(specs[i]);
            assertNotNull("Expected combined comma/emoji key in mode " + specs[i].mode, combined);
            assertTrue(combined.emojiComma);
            assertTrue(combined.hasPopups());
            assertEquals(2, combined.popups.length);
            assertEquals(KeyboardLayouts.POPUP_LABEL_EMOJI, combined.popups[0]);
            assertEquals(KeyboardLayouts.POPUP_LABEL_SETTINGS, combined.popups[1]);
            assertEquals(KeyboardLayouts.TYPE_MODIFIER, combined.type);
        }

        // FH-LTR combined key commits the FH comma glyph on tap.
        KeyboardSpec fhltr = specs[2];
        KeySpec fhCombined = findEmojiComma(fhltr);
        assertEquals(FhltrGlyphs.P_COMMA, fhCombined.code);
        assertEquals(String.valueOf((char) FhltrGlyphs.P_COMMA), fhCombined.label);

        // Standard QWERTY / symbols combined key commits an ASCII comma on tap.
        assertEquals(',', findEmojiComma(specs[0]).code);
        assertEquals(",", findEmojiComma(specs[0]).label);
        assertEquals(',', findEmojiComma(specs[3]).code);

        // QWERTY bottom row (normal, no FH, emoji enabled) has 5 keys in Gboard order.
        assertEquals(5, specs[1].rows[3].keys.length);
        assertEquals(KeyboardLayouts.KEYCODE_MODE_SYMBOLS, specs[1].rows[3].keys[0].code);
        assertTrue(specs[1].rows[3].keys[1].emojiComma);
        assertEquals(KeyboardLayouts.KEYCODE_SPACE, specs[1].rows[3].keys[2].code);
        assertEquals('.', specs[1].rows[3].keys[3].code);
        assertEquals(KeyboardLayouts.KEYCODE_ENTER, specs[1].rows[3].keys[4].code);

        // FH-LTR bottom row with emoji enabled is also merged.
        assertEquals(6, fhltr.rows[3].keys.length);
        assertTrue(fhltr.rows[3].keys[2].emojiComma);
    }

    @Test
    public void numberRowInsertedOnlyWhenRequestedForLetterLayouts() {
        KeyboardSpec qwertyFour = KeyboardLayouts.build(
                KeyboardLayouts.MODE_QWERTY, KeyboardLayouts.VARIANT_NORMAL, "\u21B5",
                false, true, false);
        assertEquals(4, qwertyFour.rows.length);

        KeyboardSpec qwertyFive = KeyboardLayouts.build(
                KeyboardLayouts.MODE_QWERTY, KeyboardLayouts.VARIANT_NORMAL, "\u21B5",
                false, true, true);
        assertEquals(5, qwertyFive.rows.length);
        assertEquals(10, qwertyFive.rows[0].keys.length);
        String digits = "1234567890";
        for (int i = 0; i < 10; i++) {
            assertEquals(String.valueOf(digits.charAt(i)), qwertyFive.rows[0].keys[i].label);
            assertEquals(digits.charAt(i), qwertyFive.rows[0].keys[i].code);
        }

        KeyboardSpec fhltrFive = KeyboardLayouts.build(
                KeyboardLayouts.MODE_FHLTR, KeyboardLayouts.VARIANT_NORMAL, "\u21B5",
                true, true, true);
        assertEquals(5, fhltrFive.rows.length);
        assertEquals("1", fhltrFive.rows[0].keys[0].label);
        assertEquals("0", fhltrFive.rows[0].keys[9].label);

        // Symbols pages and numpad/phone are unaffected.
        KeyboardSpec symbols = KeyboardLayouts.build(
                KeyboardLayouts.MODE_SYMBOLS_1, KeyboardLayouts.VARIANT_NORMAL, "\u21B5",
                true, true, true);
        assertEquals(4, symbols.rows.length);
    }

    @Test
    public void hidingEmojiKeyMovesEmojiAndSettingsToSymbolsLongPress() {
        KeyboardSpec qwerty = KeyboardLayouts.build(
                KeyboardLayouts.MODE_QWERTY, KeyboardLayouts.VARIANT_NORMAL, "\u21B5",
                true, false, false);
        assertNull(findByCode(qwerty, KeyboardLayouts.KEYCODE_EMOJI));
        KeySpec symbols = findByCode(qwerty, KeyboardLayouts.KEYCODE_MODE_SYMBOLS);
        assertNotNull(symbols);
        assertTrue(symbols.hasPopups());
        assertEquals(2, symbols.popups.length);
        assertEquals(KeyboardLayouts.POPUP_LABEL_EMOJI, symbols.popups[0]);
        assertEquals(KeyboardLayouts.POPUP_LABEL_SETTINGS, symbols.popups[1]);

        KeyboardSpec fhltr = KeyboardLayouts.build(
                KeyboardLayouts.MODE_FHLTR, KeyboardLayouts.VARIANT_NORMAL, "\u21B5",
                true, false, false);
        assertNull(findByCode(fhltr, KeyboardLayouts.KEYCODE_EMOJI));
        KeySpec fhltrSymbols = findByCode(fhltr, KeyboardLayouts.KEYCODE_MODE_SYMBOLS);
        assertNotNull(fhltrSymbols);
        assertTrue(fhltrSymbols.hasPopups());
        assertEquals(KeyboardLayouts.POPUP_LABEL_EMOJI, fhltrSymbols.popups[0]);

        KeyboardSpec symbolsPage = KeyboardLayouts.build(
                KeyboardLayouts.MODE_SYMBOLS_1, KeyboardLayouts.VARIANT_NORMAL, "\u21B5",
                true, false, false);
        assertNull(findByCode(symbolsPage, KeyboardLayouts.KEYCODE_EMOJI));

        // With the emoji key enabled, the combined comma/emoji key owns Emoji + Settings and
        // ?123 keeps its normal tap-only behaviour.
        KeyboardSpec withEmoji = KeyboardLayouts.build(
                KeyboardLayouts.MODE_QWERTY, KeyboardLayouts.VARIANT_NORMAL, "\u21B5",
                true, true, false);
        KeySpec combined = findEmojiComma(withEmoji);
        assertNotNull(combined);
        assertEquals(KeyboardLayouts.POPUP_LABEL_EMOJI, combined.popups[0]);
        assertEquals(KeyboardLayouts.POPUP_LABEL_SETTINGS, combined.popups[1]);
        KeySpec plainSymbols = findByCode(withEmoji, KeyboardLayouts.KEYCODE_MODE_SYMBOLS);
        assertNotNull(plainSymbols);
        assertTrue(!plainSymbols.hasPopups());

        // With the emoji key disabled, the comma key is plain and ?123 keeps Emoji + Settings.
        KeySpec hiddenComma = findByCode(qwerty, ',');
        assertNotNull(hiddenComma);
        assertFalse(hiddenComma.emojiComma);
        assertFalse(contains(hiddenComma.popups, KeyboardLayouts.POPUP_LABEL_EMOJI));
        assertFalse(contains(hiddenComma.popups, KeyboardLayouts.POPUP_LABEL_SETTINGS));
    }

    @Test
    public void hiddenFhSwitcherKeepsScriptOnlyInEmojiPopupNotSymbolKey() {
        // QWERTY normal, emoji key enabled: combined key popup [Emoji, FH, Settings]; ?123 plain.
        KeyboardSpec qwerty = KeyboardLayouts.build(
                KeyboardLayouts.MODE_QWERTY, KeyboardLayouts.VARIANT_NORMAL, "\u21B5",
                false, true, false, true, KeyboardLayouts.POPUP_LABEL_FH);
        assertNull(findByCode(qwerty, KeyboardLayouts.KEYCODE_SWITCH_SCRIPT));
        KeySpec combined = findEmojiComma(qwerty);
        assertNotNull(combined);
        assertEquals(3, combined.popups.length);
        assertEquals(KeyboardLayouts.POPUP_LABEL_EMOJI, combined.popups[0]);
        assertEquals(KeyboardLayouts.POPUP_LABEL_FH, combined.popups[1]);
        assertEquals(KeyboardLayouts.POPUP_LABEL_SETTINGS, combined.popups[2]);
        KeySpec symbols = findByCode(qwerty, KeyboardLayouts.KEYCODE_MODE_SYMBOLS);
        assertNotNull(symbols);
        assertFalse(symbols.hasPopups());

        // QWERTY normal, emoji key disabled: ?123 popup stays [Emoji, Settings] (no FH).
        KeyboardSpec qwertyNoEmoji = KeyboardLayouts.build(
                KeyboardLayouts.MODE_QWERTY, KeyboardLayouts.VARIANT_NORMAL, "\u21B5",
                false, false, false, true, KeyboardLayouts.POPUP_LABEL_FH);
        assertNull(findEmojiComma(qwertyNoEmoji));
        KeySpec symbolsNoEmoji = findByCode(qwertyNoEmoji, KeyboardLayouts.KEYCODE_MODE_SYMBOLS);
        assertNotNull(symbolsNoEmoji);
        assertEquals(2, symbolsNoEmoji.popups.length);
        assertEquals(KeyboardLayouts.POPUP_LABEL_EMOJI, symbolsNoEmoji.popups[0]);
        assertEquals(KeyboardLayouts.POPUP_LABEL_SETTINGS, symbolsNoEmoji.popups[1]);

        // FH-LTR with standalone EN key hidden: popup offers EN, rows shrink to 5 keys.
        KeyboardSpec fhltr = KeyboardLayouts.build(
                KeyboardLayouts.MODE_FHLTR, KeyboardLayouts.VARIANT_NORMAL, "\u21B5",
                false, true, false, true, KeyboardLayouts.POPUP_LABEL_EN);
        assertNull(findByCode(fhltr, KeyboardLayouts.KEYCODE_SWITCH_SCRIPT));
        assertEquals(5, fhltr.rows[3].keys.length);
        KeySpec fhCombined = findEmojiComma(fhltr);
        assertNotNull(fhCombined);
        assertEquals(3, fhCombined.popups.length);
        assertEquals(KeyboardLayouts.POPUP_LABEL_EMOJI, fhCombined.popups[0]);
        assertEquals(KeyboardLayouts.POPUP_LABEL_EN, fhCombined.popups[1]);
        assertEquals(KeyboardLayouts.POPUP_LABEL_SETTINGS, fhCombined.popups[2]);
        KeySpec fhSymbols = findByCode(fhltr, KeyboardLayouts.KEYCODE_MODE_SYMBOLS);
        assertNotNull(fhSymbols);
        assertFalse(fhSymbols.hasPopups());

        KeyboardSpec fhltrNoEmoji = KeyboardLayouts.build(
                KeyboardLayouts.MODE_FHLTR, KeyboardLayouts.VARIANT_NORMAL, "\u21B5",
                false, false, false, true, KeyboardLayouts.POPUP_LABEL_EN);
        assertNull(findByCode(fhltrNoEmoji, KeyboardLayouts.KEYCODE_SWITCH_SCRIPT));
        assertNull(findEmojiComma(fhltrNoEmoji));
        assertEquals(5, fhltrNoEmoji.rows[3].keys.length);
        KeySpec fhSymbolsNoEmoji = findByCode(fhltrNoEmoji, KeyboardLayouts.KEYCODE_MODE_SYMBOLS);
        assertEquals(2, fhSymbolsNoEmoji.popups.length);
        assertEquals(KeyboardLayouts.POPUP_LABEL_EMOJI, fhSymbolsNoEmoji.popups[0]);
        assertEquals(KeyboardLayouts.POPUP_LABEL_SETTINGS, fhSymbolsNoEmoji.popups[1]);

        // Symbols1 combined emoji popup still carries the script item.
        KeyboardSpec symbolsPage = KeyboardLayouts.build(
                KeyboardLayouts.MODE_SYMBOLS_1, KeyboardLayouts.VARIANT_NORMAL, "\u21B5",
                false, true, false, true, KeyboardLayouts.POPUP_LABEL_FH);
        KeySpec pageCombined = findEmojiComma(symbolsPage);
        assertNotNull(pageCombined);
        assertEquals(3, pageCombined.popups.length);
        assertEquals(KeyboardLayouts.POPUP_LABEL_FH, pageCombined.popups[1]);

        // Symbols2 / email ?123 keys never get FH injected.
        KeyboardSpec symbols2 = KeyboardLayouts.build(
                KeyboardLayouts.MODE_SYMBOLS_2, KeyboardLayouts.VARIANT_NORMAL, "\u21B5",
                false, false, false, true, KeyboardLayouts.POPUP_LABEL_FH);
        KeySpec page2Symbols = findByCode(symbols2, KeyboardLayouts.KEYCODE_MODE_SYMBOLS);
        assertNotNull(page2Symbols);
        assertEquals(2, page2Symbols.popups.length);
        assertEquals(KeyboardLayouts.POPUP_LABEL_EMOJI, page2Symbols.popups[0]);
        assertEquals(KeyboardLayouts.POPUP_LABEL_SETTINGS, page2Symbols.popups[1]);

        KeyboardSpec email = KeyboardLayouts.build(
                KeyboardLayouts.MODE_QWERTY, KeyboardLayouts.VARIANT_EMAIL, "Send",
                false, true, false, true, KeyboardLayouts.POPUP_LABEL_FH);
        KeySpec emailSymbols = findByCode(email, KeyboardLayouts.KEYCODE_MODE_SYMBOLS);
        assertNotNull(emailSymbols);
        assertFalse(emailSymbols.hasPopups());
    }

    private static KeySpec findEmojiComma(KeyboardSpec spec) {
        for (int r = 0; r < spec.rows.length; r++) {
            KeySpec[] keys = spec.rows[r].keys;
            for (int c = 0; c < keys.length; c++) {
                if (keys[c].emojiComma) {
                    return keys[c];
                }
            }
        }
        return null;
    }

    private static boolean contains(String[] items, String value) {
        if (items == null) {
            return false;
        }
        for (int i = 0; i < items.length; i++) {
            if (value.equals(items[i])) {
                return true;
            }
        }
        return false;
    }

    private static KeySpec findByCode(KeyboardSpec spec, int code) {
        for (int r = 0; r < spec.rows.length; r++) {
            KeySpec[] keys = spec.rows[r].keys;
            for (int c = 0; c < keys.length; c++) {
                if (keys[c].code == code) {
                    return keys[c];
                }
            }
        }
        return null;
    }

    private static Set<String> collectLabels(KeyboardSpec spec) {
        Set<String> labels = new HashSet<String>();
        for (int r = 0; r < spec.rows.length; r++) {
            KeySpec[] keys = spec.rows[r].keys;
            for (int c = 0; c < keys.length; c++) {
                if (keys[c].label != null) {
                    labels.add(keys[c].label);
                }
            }
        }
        return labels;
    }
}
