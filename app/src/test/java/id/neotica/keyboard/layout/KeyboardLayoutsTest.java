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
import static org.junit.Assert.assertNotNull;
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
            assertEquals(String.valueOf(expectedDigits.charAt(i)), topRow.keys[i].hint);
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
    public void emojiKeyHasSettingsLongPressPopupAcrossModes() {
        KeyboardSpec[] specs = new KeyboardSpec[]{
                KeyboardLayouts.build(KeyboardLayouts.MODE_QWERTY, KeyboardLayouts.VARIANT_NORMAL, "\u21B5", true),
                KeyboardLayouts.build(KeyboardLayouts.MODE_QWERTY, KeyboardLayouts.VARIANT_NORMAL, "\u21B5", false),
                KeyboardLayouts.build(KeyboardLayouts.MODE_FHLTR, KeyboardLayouts.VARIANT_NORMAL, "\u21B5", true),
                KeyboardLayouts.build(KeyboardLayouts.MODE_SYMBOLS_1, KeyboardLayouts.VARIANT_NORMAL, "\u21B5", true),
        };
        for (int i = 0; i < specs.length; i++) {
            KeySpec emoji = findByCode(specs[i], KeyboardLayouts.KEYCODE_EMOJI);
            assertNotNull("Expected emoji key in mode " + specs[i].mode, emoji);
            assertTrue("Expected long-press popups on emoji key", emoji.hasPopups());
            assertEquals(KeyboardLayouts.POPUP_LABEL_SETTINGS, emoji.popups[0]);
        }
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
