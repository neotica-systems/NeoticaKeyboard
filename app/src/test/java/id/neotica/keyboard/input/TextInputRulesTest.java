package id.neotica.keyboard.input;

import android.text.InputType;

import org.junit.Test;

import id.neotica.keyboard.layout.KeyboardLayouts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TextInputRulesTest {

    private static final int NORMAL_TEXT = InputType.TYPE_CLASS_TEXT;
    private static final int PASSWORD = InputType.TYPE_CLASS_TEXT
            | InputType.TYPE_TEXT_VARIATION_PASSWORD;
    private static final int WEB_PASSWORD = InputType.TYPE_CLASS_TEXT | 0x000000e0;
    private static final int EMAIL = InputType.TYPE_CLASS_TEXT
            | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS;
    private static final int URI = InputType.TYPE_CLASS_TEXT
            | InputType.TYPE_TEXT_VARIATION_URI;

    @Test
    public void identifiesPasswordInputTypes() {
        assertTrue(TextInputRules.isPasswordInputType(PASSWORD));
        assertTrue(TextInputRules.isPasswordInputType(WEB_PASSWORD));
        assertTrue(TextInputRules.isPasswordInputType(
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD));
        assertFalse(TextInputRules.isPasswordInputType(NORMAL_TEXT));
        assertFalse(TextInputRules.isPasswordInputType(EMAIL));
        assertFalse(TextInputRules.isPasswordInputType(InputType.TYPE_CLASS_NUMBER));
    }

    @Test
    public void numberRowVisibilityCombinesGeneralAndPasswordToggles() {
        assertFalse(TextInputRules.shouldShowNumberRow(false, false, NORMAL_TEXT));
        assertFalse(TextInputRules.shouldShowNumberRow(false, false, PASSWORD));
        assertTrue(TextInputRules.shouldShowNumberRow(true, false, NORMAL_TEXT));
        assertTrue(TextInputRules.shouldShowNumberRow(true, false, PASSWORD));
        assertFalse(TextInputRules.shouldShowNumberRow(false, true, NORMAL_TEXT));
        assertFalse(TextInputRules.shouldShowNumberRow(false, true, EMAIL));
        assertTrue(TextInputRules.shouldShowNumberRow(false, true, PASSWORD));
        assertTrue(TextInputRules.shouldShowNumberRow(false, true, WEB_PASSWORD));
        assertTrue(TextInputRules.shouldShowNumberRow(true, true, NORMAL_TEXT));
    }

    @Test
    public void smartTextEligibilityExcludesPasswordEmailAndUrl() {
        assertTrue(TextInputRules.isEligibleForSmartText(NORMAL_TEXT));
        assertFalse(TextInputRules.isEligibleForSmartText(PASSWORD));
        assertFalse(TextInputRules.isEligibleForSmartText(WEB_PASSWORD));
        assertFalse(TextInputRules.isEligibleForSmartText(EMAIL));
        assertFalse(TextInputRules.isEligibleForSmartText(URI));
        assertFalse(TextInputRules.isEligibleForSmartText(InputType.TYPE_CLASS_NUMBER));
        assertFalse(TextInputRules.isEligibleForSmartText(InputType.TYPE_CLASS_PHONE));
    }

    @Test
    public void detectsSentencePunctuationIncludingFhltrGlyphs() {
        String punctuation = ".,?!;:";
        for (int i = 0; i < punctuation.length(); i++) {
            assertTrue(TextInputRules.isSentencePunctuation(punctuation.charAt(i)));
        }
        assertTrue(TextInputRules.isSentencePunctuation('\uE040'));
        assertTrue(TextInputRules.isSentencePunctuation('\uE041'));
        assertFalse(TextInputRules.isSentencePunctuation('\''));
        assertFalse(TextInputRules.isSentencePunctuation('a'));
        assertFalse(TextInputRules.isSentencePunctuation(' '));
    }

    @Test
    public void autoSpaceOnlyForSingleEligiblePunctuationAndNotDigitDecimals() {
        assertTrue(TextInputRules.shouldAutoSpaceAfter(".", 'o', NORMAL_TEXT));
        assertTrue(TextInputRules.shouldAutoSpaceAfter("?", '\0', NORMAL_TEXT));
        assertTrue(TextInputRules.shouldAutoSpaceAfter("\uE040", 'a', NORMAL_TEXT));
        assertTrue(TextInputRules.shouldAutoSpaceAfter("\uE041", 'a', NORMAL_TEXT));

        // Numeric decimals/thousands keep no automatic space.
        assertFalse(TextInputRules.shouldAutoSpaceAfter(".", '3', NORMAL_TEXT));
        assertFalse(TextInputRules.shouldAutoSpaceAfter(",", '1', NORMAL_TEXT));
        assertFalse(TextInputRules.shouldAutoSpaceAfter("\uE040", '3', NORMAL_TEXT));
        assertTrue(TextInputRules.shouldAutoSpaceAfter("?", '3', NORMAL_TEXT));

        // Multi-character strings, apostrophes and ineligible fields are ignored.
        assertFalse(TextInputRules.shouldAutoSpaceAfter("...", 'o', NORMAL_TEXT));
        assertFalse(TextInputRules.shouldAutoSpaceAfter("'", 'o', NORMAL_TEXT));
        assertFalse(TextInputRules.shouldAutoSpaceAfter(".", 'o', PASSWORD));
        assertFalse(TextInputRules.shouldAutoSpaceAfter(".", 'o', EMAIL));
        assertFalse(TextInputRules.shouldAutoSpaceAfter(".", 'o', URI));
    }

    @Test
    public void doubleSpaceConvertedOnlyWithinTimeoutAfterSpace() {
        assertTrue(TextInputRules.shouldConvertDoubleSpace(
                true, NORMAL_TEXT, 1000L, 1300L, "hello "));
        assertTrue(TextInputRules.shouldConvertDoubleSpace(
                true, NORMAL_TEXT, 1000L, 1450L, " "));

        // Too slow, wrong timing, missing trailing space, disabled, or ineligible field.
        assertFalse(TextInputRules.shouldConvertDoubleSpace(
                true, NORMAL_TEXT, 1000L, 1500L, "hello "));
        assertFalse(TextInputRules.shouldConvertDoubleSpace(
                true, NORMAL_TEXT, 0L, 1300L, "hello "));
        assertFalse(TextInputRules.shouldConvertDoubleSpace(
                true, NORMAL_TEXT, 1000L, 900L, "hello "));
        assertFalse(TextInputRules.shouldConvertDoubleSpace(
                true, NORMAL_TEXT, 1000L, 1200L, "hello"));
        assertFalse(TextInputRules.shouldConvertDoubleSpace(
                true, NORMAL_TEXT, 1000L, 1200L, ""));
        assertFalse(TextInputRules.shouldConvertDoubleSpace(
                true, NORMAL_TEXT, 1000L, 1200L, null));
        assertFalse(TextInputRules.shouldConvertDoubleSpace(
                false, NORMAL_TEXT, 1000L, 1200L, "hello "));
        assertFalse(TextInputRules.shouldConvertDoubleSpace(
                true, PASSWORD, 1000L, 1200L, "hello "));
        assertFalse(TextInputRules.shouldConvertDoubleSpace(
                true, EMAIL, 1000L, 1200L, "hello "));
    }

    @Test
    public void apostropheAndSymbolsModeDetection() {
        assertTrue(TextInputRules.isApostrophe("'"));
        assertTrue(TextInputRules.isApostrophe("\u2018"));
        assertTrue(TextInputRules.isApostrophe("\u2019"));
        assertFalse(TextInputRules.isApostrophe("\""));
        assertFalse(TextInputRules.isApostrophe("a"));
        assertFalse(TextInputRules.isApostrophe("''"));

        assertTrue(TextInputRules.isSymbolsMode(KeyboardLayouts.MODE_SYMBOLS_1));
        assertTrue(TextInputRules.isSymbolsMode(KeyboardLayouts.MODE_SYMBOLS_2));
        assertFalse(TextInputRules.isSymbolsMode(KeyboardLayouts.MODE_QWERTY));
        assertFalse(TextInputRules.isSymbolsMode(KeyboardLayouts.MODE_FHLTR));
    }

    @Test
    public void periodFollowsActiveScript() {
        assertEquals(".", TextInputRules.periodForScript(false));
        assertEquals(String.valueOf((char) 0xE040), TextInputRules.periodForScript(true));
    }
}
