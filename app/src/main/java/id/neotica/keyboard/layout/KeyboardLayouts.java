package id.neotica.keyboard.layout;

import android.text.InputType;
import android.view.inputmethod.EditorInfo;

/**
 * Pure-Java keyboard layout definitions for Neotica Keyboard.
 *
 * <p>Covers QWERTY (normal, email, URL variants), Symbols Page 1 (?123),
 * Symbols Page 2 (=\< with modern NeoticaOS currencies ₹ ₿ ₽ ₺ € £ ¥ ¢),
 * Numpad (TYPE_CLASS_NUMBER), and Phone (TYPE_CLASS_PHONE).
 */
public final class KeyboardLayouts {

    // Layout modes
    public static final int MODE_QWERTY = 0;
    public static final int MODE_SYMBOLS_1 = 1;
    public static final int MODE_SYMBOLS_2 = 2;
    public static final int MODE_NUMBER = 3;
    public static final int MODE_PHONE = 4;
    public static final int MODE_FHLTR = 5;

    // Bottom-row variants for QWERTY
    public static final int VARIANT_NORMAL = 0;
    public static final int VARIANT_EMAIL = 1;
    public static final int VARIANT_URL = 2;

    // Special key codes (negative; positive codes are Unicode codepoints)
    public static final int KEYCODE_SHIFT = -1;
    public static final int KEYCODE_MODE_SYMBOLS = -2;
    public static final int KEYCODE_ENTER = -4;
    public static final int KEYCODE_DELETE = -5;
    public static final int KEYCODE_MODE_ALPHA = -10;
    public static final int KEYCODE_MODE_SYMBOLS_2 = -11;
    public static final int KEYCODE_EMOJI = -12;
    public static final int KEYCODE_COMMIT_STRING = -13;
    public static final int KEYCODE_SWITCH_SCRIPT = -14;
    public static final int KEYCODE_OPEN_SETTINGS = -15;
    public static final int KEYCODE_SPACE = 32;

    /** Label shown in the Emoji key's long-press popup to launch Keyboard Settings. */
    public static final String POPUP_LABEL_SETTINGS = "Settings";
    /** Label shown in the ?123 key's long-press popup to open the Emoji panel (emoji key hidden). */
    public static final String POPUP_LABEL_EMOJI = "Emoji";
    /** Popup label to switch to FH-LTR when the standalone FH/EN switcher key is hidden. */
    public static final String POPUP_LABEL_FH = "FH";
    /** Popup label to switch back to QWERTY when the standalone FH/EN switcher key is hidden. */
    public static final String POPUP_LABEL_EN = "EN";

    // Key visual types
    public static final int TYPE_CHAR = 0;
    public static final int TYPE_MODIFIER = 1;
    public static final int TYPE_ACTION = 2;
    public static final int TYPE_SPACE = 3;

    // Compile-time mirror of InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS (API 11)
    private static final int VARIATION_WEB_EMAIL_ADDRESS = 0x000000d0;

    private KeyboardLayouts() {}

    /** Immutable definition of a single keycap. */
    public static final class KeySpec {
        public final int code;
        public final String label;
        public final String shiftedLabel;
        /** Optional secondary text hint. Rendered top-left when {@link #hintOnLeft} is true. */
        public final String hint;
        public final boolean hintOnLeft;
        /**
         * Gboard-style symbol hint rendered top-right (digit row / symbol placement). Hidden
         * together with long-press popups when "Touch and hold keys for symbols" is off.
         */
        public final String symbolHint;
        public final String[] popups;
        public final String commitText;
        public final float weight;
        public final int type;
        public final boolean repeatable;
        /** Combined Gboard-style comma/emoji key: tap commits the label, long-press Emoji/Settings. */
        public final boolean emojiComma;

        public KeySpec(
                int code,
                String label,
                String shiftedLabel,
                String hint,
                String[] popups,
                String commitText,
                float weight,
                int type,
                boolean repeatable) {
            this(code, label, shiftedLabel, hint, false, null, popups, commitText,
                    weight, type, repeatable, false);
        }

        public KeySpec(
                int code,
                String label,
                String shiftedLabel,
                String hint,
                boolean hintOnLeft,
                String symbolHint,
                String[] popups,
                String commitText,
                float weight,
                int type,
                boolean repeatable,
                boolean emojiComma) {
            this.code = code;
            this.label = label;
            this.shiftedLabel = shiftedLabel;
            this.hint = hint;
            this.hintOnLeft = hintOnLeft;
            this.symbolHint = symbolHint;
            this.popups = popups;
            this.commitText = commitText;
            this.weight = weight;
            this.type = type;
            this.repeatable = repeatable;
            this.emojiComma = emojiComma;
        }

        public String getDisplayLabel(boolean shifted) {
            if (shifted && shiftedLabel != null) {
                return shiftedLabel;
            }
            return label;
        }

        public boolean hasPopups() {
            return popups != null && popups.length > 0;
        }
    }

    /** A horizontal row of keys with optional symmetric side padding (in weight units). */
    public static final class KeyRow {
        public final KeySpec[] keys;
        public final float sidePaddingWeight;

        public KeyRow(KeySpec[] keys, float sidePaddingWeight) {
            this.keys = keys;
            this.sidePaddingWeight = sidePaddingWeight;
        }

        public float getTotalWeight() {
            float total = sidePaddingWeight * 2f;
            for (int i = 0; i < keys.length; i++) {
                total += keys[i].weight;
            }
            return total;
        }
    }

    /** Complete keyboard specification. */
    public static final class KeyboardSpec {
        public final int mode;
        public final int variant;
        public final KeyRow[] rows;

        public KeyboardSpec(int mode, int variant, KeyRow[] rows) {
            this.mode = mode;
            this.variant = variant;
            this.rows = rows;
        }
    }

    /** Resolves initial keyboard mode from {@link EditorInfo#inputType}. */
    public static int resolveModeForInputType(int inputType) {
        int klass = inputType & InputType.TYPE_MASK_CLASS;
        if (klass == InputType.TYPE_CLASS_PHONE) {
            return MODE_PHONE;
        }
        if (klass == InputType.TYPE_CLASS_NUMBER || klass == InputType.TYPE_CLASS_DATETIME) {
            return MODE_NUMBER;
        }
        return MODE_QWERTY;
    }

    /** Resolves QWERTY bottom-row variant (normal, email, URL) from {@link EditorInfo#inputType}. */
    public static int resolveVariantForInputType(int inputType) {
        int klass = inputType & InputType.TYPE_MASK_CLASS;
        if (klass != InputType.TYPE_CLASS_TEXT) {
            return VARIANT_NORMAL;
        }
        int variation = inputType & InputType.TYPE_MASK_VARIATION;
        if (variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                || variation == VARIATION_WEB_EMAIL_ADDRESS) {
            return VARIANT_EMAIL;
        }
        if (variation == InputType.TYPE_TEXT_VARIATION_URI) {
            return VARIANT_URL;
        }
        return VARIANT_NORMAL;
    }

    /** Resolves context-aware Enter key label from {@link EditorInfo#imeOptions}. */
    public static String resolveEnterLabel(int imeOptions) {
        if ((imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) {
            return "\u21B5";
        }
        int action = imeOptions & EditorInfo.IME_MASK_ACTION;
        switch (action) {
            case EditorInfo.IME_ACTION_GO:
                return "Go";
            case EditorInfo.IME_ACTION_SEARCH:
                return "Search";
            case EditorInfo.IME_ACTION_SEND:
                return "Send";
            case EditorInfo.IME_ACTION_NEXT:
                return "Next";
            case EditorInfo.IME_ACTION_DONE:
                return "Done";
            default:
                return "\u21B5";
        }
    }

    /** Returns the IME action ID to perform on Enter, or {@link EditorInfo#IME_ACTION_NONE} for newline. */
    public static int resolveEnterAction(int imeOptions) {
        if ((imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) {
            return EditorInfo.IME_ACTION_NONE;
        }
        int action = imeOptions & EditorInfo.IME_MASK_ACTION;
        switch (action) {
            case EditorInfo.IME_ACTION_GO:
            case EditorInfo.IME_ACTION_SEARCH:
            case EditorInfo.IME_ACTION_SEND:
            case EditorInfo.IME_ACTION_NEXT:
            case EditorInfo.IME_ACTION_DONE:
                return action;
            default:
                return EditorInfo.IME_ACTION_NONE;
        }
    }

    /** Builds the {@link KeyboardSpec} for the given mode, variant, and Enter label. */
    public static KeyboardSpec build(int mode, int variant, String enterLabel) {
        return build(mode, variant, enterLabel, false, true, false, true, null);
    }

    /**
     * Builds the {@link KeyboardSpec} for the given mode, variant, Enter label, and optional
     * FH-LTR script toggle key on the QWERTY bottom row.
     */
    public static KeyboardSpec build(int mode, int variant, String enterLabel, boolean fhltrEnabled) {
        return build(mode, variant, enterLabel, fhltrEnabled, true, false, true, null);
    }

    /**
     * Builds the {@link KeyboardSpec} with layout options:
     * emoji key visibility, optional number row, FH script toggle, and Enter label.
     */
    public static KeyboardSpec build(
            int mode,
            int variant,
            String enterLabel,
            boolean fhltrEnabled,
            boolean emojiKeyEnabled,
            boolean showNumberRow) {
        return build(mode, variant, enterLabel, fhltrEnabled, emojiKeyEnabled,
                showNumberRow, true, null);
    }

    /**
     * Builds the {@link KeyboardSpec} with all layout options, including whether FH-LTR Latin
     * sub-hints are shown (top-left).
     */
    public static KeyboardSpec build(
            int mode,
            int variant,
            String enterLabel,
            boolean fhltrEnabled,
            boolean emojiKeyEnabled,
            boolean showNumberRow,
            boolean fhltrLatinHints) {
        return build(mode, variant, enterLabel, fhltrEnabled, emojiKeyEnabled,
                showNumberRow, fhltrLatinHints, null);
    }

    /**
     * Builds the {@link KeyboardSpec} with all layout options plus an optional script-switch
     * popup label ({@link #POPUP_LABEL_FH} or {@link #POPUP_LABEL_EN}) injected into emoji/?123
     * long-press popups when the standalone FH/EN switcher key is hidden.
     */
    public static KeyboardSpec build(
            int mode,
            int variant,
            String enterLabel,
            boolean fhltrEnabled,
            boolean emojiKeyEnabled,
            boolean showNumberRow,
            boolean fhltrLatinHints,
            String scriptPopupLabel) {
        String resolvedEnter = (enterLabel == null || enterLabel.length() == 0) ? "\u21B5" : enterLabel;
        switch (mode) {
            case MODE_SYMBOLS_1:
                return buildSymbols1(resolvedEnter, emojiKeyEnabled, scriptPopupLabel);
            case MODE_SYMBOLS_2:
                return buildSymbols2(resolvedEnter, emojiKeyEnabled, scriptPopupLabel);
            case MODE_NUMBER:
                return buildNumpad(resolvedEnter);
            case MODE_PHONE:
                return buildPhone(resolvedEnter);
            case MODE_FHLTR:
                return buildFhltr(resolvedEnter, emojiKeyEnabled, showNumberRow,
                        fhltrLatinHints, fhltrEnabled, scriptPopupLabel);
            case MODE_QWERTY:
            default:
                return buildQwerty(variant, resolvedEnter, fhltrEnabled, emojiKeyEnabled,
                        showNumberRow, scriptPopupLabel);
        }
    }

    private static KeyboardSpec buildQwerty(
            int variant,
            String enterLabel,
            boolean fhltrEnabled,
            boolean emojiKeyEnabled,
            boolean showNumberRow,
            String scriptPopupLabel) {
        // Gboard-style symbol placement: digits on row 1, @ # $ _ & - + ( ) on row 2,
        // * " ' : ; ! ? on row 3. Symbols are the top-right hint and first long-press item,
        // with accented Latin variants preserved after them.
        KeyRow row1 = new KeyRow(new KeySpec[]{
                alpha('q', "1", chars("1")),
                alpha('w', "2", chars("2")),
                alpha('e', "3", chars("3\u00E9\u00E8\u00EA\u00EB\u0113")),
                alpha('r', "4", chars("4")),
                alpha('t', "5", chars("5")),
                alpha('y', "6", chars("6\u00FD\u00FF")),
                alpha('u', "7", chars("7\u00FA\u00F9\u00FB\u00FC\u016B")),
                alpha('i', "8", chars("8\u00ED\u00EC\u00EE\u00EF\u012B")),
                alpha('o', "9", chars("9\u00F3\u00F2\u00F4\u00F5\u00F6\u00F8\u014D")),
                alpha('p', "0", chars("0")),
        }, 0f);

        KeyRow row2 = new KeyRow(new KeySpec[]{
                alpha('a', "@", chars("@\u00E1\u00E0\u00E2\u00E3\u00E4\u00E5\u00E6\u0101")),
                alpha('s', "#", chars("#\u00DF\u015B\u0161")),
                alpha('d', "$", chars("$")),
                alpha('f', "_", chars("_")),
                alpha('g', "&", chars("&")),
                alpha('h', "-", chars("-")),
                alpha('j', "+", chars("+")),
                alpha('k', "(", chars("(")),
                alpha('l', ")", chars(")")),
        }, 0.5f);

        KeyRow row3 = new KeyRow(new KeySpec[]{
                mod(KEYCODE_SHIFT, "", 1.5f, false),
                alpha('z', "*", chars("*\u017E\u017A")),
                alpha('x', "\"", chars("\"\u201C\u201D")),
                alpha('c', "'", chars("'\u2018\u2019\u00E7\u0107\u010D")),
                alpha('v', ":", chars(":")),
                alpha('b', ";", chars(";")),
                alpha('n', "!", chars("!\u00F1\u0144")),
                alpha('m', "?", chars("?")),
                mod(KEYCODE_DELETE, "", 1.5f, true),
        }, 0f);

        KeyRow row4;
        if (variant == VARIANT_EMAIL) {
            row4 = new KeyRow(new KeySpec[]{
                    symbolsKey(1.4f, emojiKeyEnabled, scriptPopupLabel),
                    sym('@', null, chars("._-"), 1.0f),
                    space(3.3f),
                    sym('.', null, chars("_-,"), 1.0f),
                    strKey(".com", new String[]{".net", ".org", ".id", ".co", ".edu"}, 1.6f),
                    action(KEYCODE_ENTER, enterLabel, 1.7f),
            }, 0f);
        } else if (variant == VARIANT_URL) {
            row4 = new KeyRow(new KeySpec[]{
                    symbolsKey(1.4f, emojiKeyEnabled, scriptPopupLabel),
                    sym('/', null, chars(":?&="), 1.0f),
                    space(3.3f),
                    sym('.', null, chars("-_~"), 1.0f),
                    strKey(".com", new String[]{".net", ".org", ".id", ".io", ".dev"}, 1.6f),
                    action(KEYCODE_ENTER, enterLabel, 1.7f),
            }, 0f);
        } else if (fhltrEnabled) {
            if (emojiKeyEnabled) {
                // Gboard-style merged comma/emoji key beside the spacebar.
                row4 = new KeyRow(new KeySpec[]{
                        symbolsKey(1.3f, true, scriptPopupLabel),
                        mod(KEYCODE_SWITCH_SCRIPT, "FH", 1.0f, false),
                        emojiCommaKey(',', ",", 1.2f, scriptPopupLabel),
                        space(4.1f),
                        sym('.', null, chars("?!,'\"-:/"), 0.9f),
                        action(KEYCODE_ENTER, enterLabel, 1.5f),
                }, 0f);
            } else {
                row4 = new KeyRow(new KeySpec[]{
                        symbolsKey(1.3f, false, scriptPopupLabel),
                        mod(KEYCODE_SWITCH_SCRIPT, "FH", 1.0f, false),
                        sym(',', null, chars(";:"), 0.9f),
                        space(4.4f),
                        sym('.', null, chars("?!,'\"-:/"), 0.9f),
                        action(KEYCODE_ENTER, enterLabel, 1.5f),
                }, 0f);
            }
        } else {
            if (emojiKeyEnabled) {
                row4 = new KeyRow(new KeySpec[]{
                        symbolsKey(1.4f, true, scriptPopupLabel),
                        emojiCommaKey(',', ",", 1.3f, scriptPopupLabel),
                        space(4.7f),
                        sym('.', null, chars("?!,'\"-:/"), 1.0f),
                        action(KEYCODE_ENTER, enterLabel, 1.6f),
                }, 0f);
            } else {
                row4 = new KeyRow(new KeySpec[]{
                        symbolsKey(1.4f, false, scriptPopupLabel),
                        sym(',', null, chars(";:"), 1.0f),
                        space(5.0f),
                        sym('.', null, chars("?!,'\"-:/"), 1.0f),
                        action(KEYCODE_ENTER, enterLabel, 1.6f),
                }, 0f);
            }
        }

        if (showNumberRow) {
            return new KeyboardSpec(MODE_QWERTY, variant,
                    new KeyRow[]{numberRow(), row1, row2, row3, row4});
        }
        return new KeyboardSpec(MODE_QWERTY, variant, new KeyRow[]{row1, row2, row3, row4});
    }

    /**
     * QWERTY-mapped FH-LTR 2016 abugida layout (spec v0.2.0).
     * Each key renders its canonical FH-LTR vector glyph with an optional Latin sub-hint in the
     * top-left corner and the Gboard-style symbol hint top-right; Shift toggles word-initial full
     * vowel glyphs / combining marks and direct NG, and long-press offers alternate forms plus the
     * symbol and top-row digits.
     */
    private static KeyboardSpec buildFhltr(
            String enterLabel,
            boolean emojiKeyEnabled,
            boolean showNumberRow,
            boolean fhltrLatinHints,
            boolean showScriptKey,
            String scriptPopupLabel) {
        String ngStr = fhltrStr(FhltrGlyphs.C_NG);

        KeyRow row1 = new KeyRow(new KeySpec[]{
                fhltrKey(FhltrGlyphs.C_Q, null, "q", "1", new String[]{"1"}),
                fhltrKey(FhltrGlyphs.C_W, null, "w", "2", new String[]{"2"}),
                fhltrKey(FhltrGlyphs.V_E, fhltrStr(FhltrGlyphs.S_E_INIT), "e", "3",
                        new String[]{"3", fhltrStr(FhltrGlyphs.V_E), fhltrStr(FhltrGlyphs.S_E_INIT)}),
                fhltrKey(FhltrGlyphs.C_R, null, "r", "4", new String[]{"4"}),
                fhltrKey(FhltrGlyphs.C_T, null, "t", "5", new String[]{"5"}),
                fhltrKey(FhltrGlyphs.C_Y, null, "y", "6", new String[]{"6"}),
                fhltrKey(FhltrGlyphs.V_U, fhltrStr(FhltrGlyphs.S_U_INIT), "u", "7",
                        new String[]{"7", fhltrStr(FhltrGlyphs.V_U), fhltrStr(FhltrGlyphs.S_U_INIT)}),
                fhltrKey(FhltrGlyphs.V_I, fhltrStr(FhltrGlyphs.S_I_INIT), "i", "8",
                        new String[]{"8", fhltrStr(FhltrGlyphs.V_I), fhltrStr(FhltrGlyphs.S_I_INIT)}),
                fhltrKey(FhltrGlyphs.V_O, fhltrStr(FhltrGlyphs.S_O_INIT), "o", "9",
                        new String[]{"9", fhltrStr(FhltrGlyphs.V_O), fhltrStr(FhltrGlyphs.S_O_INIT)}),
                fhltrKey(FhltrGlyphs.C_P, null, "p", "0", new String[]{"0"}),
        }, 0f);

        KeyRow row2 = new KeyRow(new KeySpec[]{
                fhltrKey(FhltrGlyphs.V_A, fhltrStr(FhltrGlyphs.S_A_INIT), "a", "@",
                        new String[]{"@", fhltrStr(FhltrGlyphs.V_A), fhltrStr(FhltrGlyphs.S_A_INIT)}),
                fhltrKey(FhltrGlyphs.C_S, null, "s", "#", new String[]{"#"}),
                fhltrKey(FhltrGlyphs.C_D, null, "d", "$", new String[]{"$"}),
                fhltrKey(FhltrGlyphs.C_F, null, "f", "_", new String[]{"_"}),
                fhltrKey(FhltrGlyphs.C_G, ngStr, "g", "&", new String[]{"&", ngStr}),
                fhltrKey(FhltrGlyphs.C_H, null, "h", "-", new String[]{"-"}),
                fhltrKey(FhltrGlyphs.C_J, null, "j", "+", new String[]{"+"}),
                fhltrKey(FhltrGlyphs.C_K, null, "k", "(", new String[]{"("}),
                fhltrKey(FhltrGlyphs.C_L, null, "l", ")", new String[]{")"}),
        }, 0.5f);

        KeyRow row3 = new KeyRow(new KeySpec[]{
                mod(KEYCODE_SHIFT, "", 1.5f, false),
                fhltrKey(FhltrGlyphs.C_Z, null, "z", "*", new String[]{"*"}),
                fhltrKey(FhltrGlyphs.C_X, null, "x", "\"", new String[]{"\""}),
                fhltrKey(FhltrGlyphs.C_C, null, "c", "'", new String[]{"'"}),
                fhltrKey(FhltrGlyphs.C_V, null, "v", ":", new String[]{":"}),
                fhltrKey(FhltrGlyphs.C_B, null, "b", ";", new String[]{";"}),
                fhltrKey(FhltrGlyphs.C_N, ngStr, "n", "!", new String[]{"!", ngStr}),
                fhltrKey(FhltrGlyphs.C_M, null, "m", "?", new String[]{"?"}),
                mod(KEYCODE_DELETE, "", 1.5f, true),
        }, 0f);

        KeyRow row4;
        if (emojiKeyEnabled) {
            if (showScriptKey) {
                row4 = new KeyRow(new KeySpec[]{
                        symbolsKey(1.3f, true, scriptPopupLabel),
                        mod(KEYCODE_SWITCH_SCRIPT, "EN", 1.0f, false),
                        emojiCommaKey(FhltrGlyphs.P_COMMA, fhltrStr(FhltrGlyphs.P_COMMA), 1.2f, scriptPopupLabel),
                        space(4.1f),
                        new KeySpec(FhltrGlyphs.P_PERIOD, fhltrStr(FhltrGlyphs.P_PERIOD), null, ".",
                                new String[]{".", "?", "!", ":"}, null, 0.9f, TYPE_CHAR, false),
                        action(KEYCODE_ENTER, enterLabel, 1.5f),
                }, 0f);
            } else {
                row4 = new KeyRow(new KeySpec[]{
                        symbolsKey(1.3f, true, scriptPopupLabel),
                        emojiCommaKey(FhltrGlyphs.P_COMMA, fhltrStr(FhltrGlyphs.P_COMMA), 1.2f, scriptPopupLabel),
                        space(5.1f),
                        new KeySpec(FhltrGlyphs.P_PERIOD, fhltrStr(FhltrGlyphs.P_PERIOD), null, ".",
                                new String[]{".", "?", "!", ":"}, null, 0.9f, TYPE_CHAR, false),
                        action(KEYCODE_ENTER, enterLabel, 1.5f),
                }, 0f);
            }
        } else {
            if (showScriptKey) {
                row4 = new KeyRow(new KeySpec[]{
                        symbolsKey(1.3f, false, scriptPopupLabel),
                        mod(KEYCODE_SWITCH_SCRIPT, "EN", 1.0f, false),
                        new KeySpec(FhltrGlyphs.P_COMMA, fhltrStr(FhltrGlyphs.P_COMMA), null, ",",
                                new String[]{",", ";"}, null, 0.9f, TYPE_CHAR, false),
                        space(4.4f),
                        new KeySpec(FhltrGlyphs.P_PERIOD, fhltrStr(FhltrGlyphs.P_PERIOD), null, ".",
                                new String[]{".", "?", "!", ":"}, null, 0.9f, TYPE_CHAR, false),
                        action(KEYCODE_ENTER, enterLabel, 1.5f),
                }, 0f);
            } else {
                row4 = new KeyRow(new KeySpec[]{
                        symbolsKey(1.3f, false, scriptPopupLabel),
                        new KeySpec(FhltrGlyphs.P_COMMA, fhltrStr(FhltrGlyphs.P_COMMA), null, ",",
                                new String[]{",", ";"}, null, 0.9f, TYPE_CHAR, false),
                        space(5.4f),
                        new KeySpec(FhltrGlyphs.P_PERIOD, fhltrStr(FhltrGlyphs.P_PERIOD), null, ".",
                                new String[]{".", "?", "!", ":"}, null, 0.9f, TYPE_CHAR, false),
                        action(KEYCODE_ENTER, enterLabel, 1.5f),
                }, 0f);
            }
        }

        KeyboardSpec spec = showNumberRow
                ? new KeyboardSpec(MODE_FHLTR, VARIANT_NORMAL,
                        new KeyRow[]{numberRow(), row1, row2, row3, row4})
                : new KeyboardSpec(MODE_FHLTR, VARIANT_NORMAL, new KeyRow[]{row1, row2, row3, row4});
        return withLatinHints(spec, fhltrLatinHints);
    }

    private static KeyboardSpec withLatinHints(KeyboardSpec spec, boolean show) {
        if (show) {
            return spec;
        }
        KeyRow[] rows = new KeyRow[spec.rows.length];
        for (int r = 0; r < spec.rows.length; r++) {
            KeyRow row = spec.rows[r];
            KeySpec[] keys = new KeySpec[row.keys.length];
            for (int c = 0; c < keys.length; c++) {
                KeySpec k = row.keys[c];
                if (k.hintOnLeft && k.hint != null) {
                    keys[c] = new KeySpec(
                            k.code, k.label, k.shiftedLabel, null, true, k.symbolHint,
                            k.popups, k.commitText, k.weight, k.type, k.repeatable, k.emojiComma);
                } else {
                    keys[c] = k;
                }
            }
            rows[r] = new KeyRow(keys, row.sidePaddingWeight);
        }
        return new KeyboardSpec(spec.mode, spec.variant, rows);
    }

    private static KeySpec emojiKey(float weight) {
        return new KeySpec(KEYCODE_EMOJI, "\u263A", null, null,
                new String[]{POPUP_LABEL_SETTINGS}, null, weight, TYPE_MODIFIER, false);
    }

    /** Combined Gboard-style comma/emoji key: tap commits the comma, long-press opens Emoji/Settings. */
    private static KeySpec emojiCommaKey(int code, String label, float weight, String scriptPopupLabel) {
        String[] popups = scriptPopupLabel == null
                ? new String[]{POPUP_LABEL_EMOJI, POPUP_LABEL_SETTINGS}
                : new String[]{POPUP_LABEL_EMOJI, scriptPopupLabel, POPUP_LABEL_SETTINGS};
        return new KeySpec(code, label, null, null, false, null,
                popups, null, weight, TYPE_MODIFIER, false, true);
    }

    /**
     * ?123 key; when the dedicated emoji key is hidden, its long-press offers Emoji + Settings.
     * When the standalone FH/EN switcher is hidden, the script-switch label is injected into the
     * popup (either alongside Emoji + Settings, or as the sole popup when the emoji key is shown).
     */
    private static KeySpec symbolsKey(float weight, boolean emojiKeyEnabled, String scriptPopupLabel) {
        if (emojiKeyEnabled) {
            if (scriptPopupLabel == null) {
                return mod(KEYCODE_MODE_SYMBOLS, "?123", weight, false);
            }
            return new KeySpec(KEYCODE_MODE_SYMBOLS, "?123", null, null,
                    new String[]{scriptPopupLabel}, null, weight, TYPE_MODIFIER, false);
        }
        String[] popups = scriptPopupLabel == null
                ? new String[]{POPUP_LABEL_EMOJI, POPUP_LABEL_SETTINGS}
                : new String[]{POPUP_LABEL_EMOJI, scriptPopupLabel, POPUP_LABEL_SETTINGS};
        return new KeySpec(KEYCODE_MODE_SYMBOLS, "?123", null, null,
                popups, null, weight, TYPE_MODIFIER, false);
    }

    /** Dedicated digit row inserted above the letter rows when the number-row option is on. */
    private static KeyRow numberRow() {
        return new KeyRow(new KeySpec[]{
                sym('1', null, null, 1f),
                sym('2', null, null, 1f),
                sym('3', null, null, 1f),
                sym('4', null, null, 1f),
                sym('5', null, null, 1f),
                sym('6', null, null, 1f),
                sym('7', null, null, 1f),
                sym('8', null, null, 1f),
                sym('9', null, null, 1f),
                sym('0', null, null, 1f),
        }, 0f);
    }

    private static KeySpec fhltrKey(
            int codePoint,
            String shiftedLabel,
            String latinHint,
            String symbolHint,
            String[] popups) {
        return new KeySpec(codePoint, fhltrStr(codePoint), shiftedLabel, latinHint, true,
                symbolHint, popups, null, 1.0f, TYPE_CHAR, false, false);
    }

    private static String fhltrStr(int codePoint) {
        return String.valueOf((char) codePoint);
    }

    private static KeyboardSpec buildSymbols1(
            String enterLabel, boolean emojiKeyEnabled, String scriptPopupLabel) {
        KeyRow row1 = new KeyRow(new KeySpec[]{
                sym('1', null, chars("\u00B9\u00BD\u2153\u00BC"), 1f),
                sym('2', null, chars("\u00B2\u2154"), 1f),
                sym('3', null, chars("\u00B3\u00BE"), 1f),
                sym('4', null, null, 1f),
                sym('5', null, null, 1f),
                sym('6', null, null, 1f),
                sym('7', null, null, 1f),
                sym('8', null, null, 1f),
                sym('9', null, null, 1f),
                sym('0', null, chars("\u00B0\u2070"), 1f),
        }, 0f);

        KeyRow row2 = new KeyRow(new KeySpec[]{
                sym('@', null, null, 1f),
                sym('#', null, null, 1f),
                sym('$', null, chars("\u20B9\u20BF\u20BD\u20BA\u20AC\u00A3\u00A5\u00A2"), 1f),
                sym('_', null, null, 1f),
                sym('&', null, null, 1f),
                sym('-', null, chars("\u2013\u2014"), 1f),
                sym('+', null, chars("\u00B1"), 1f),
                sym('(', null, chars("[{<"), 1f),
                sym(')', null, chars("]}>"), 1f),
                sym('/', null, chars("\\"), 1f),
        }, 0f);

        KeyRow row3 = new KeyRow(new KeySpec[]{
                mod(KEYCODE_MODE_SYMBOLS_2, "=\\<", 1.5f, false),
                sym('*', null, chars("\u2022\u00D7"), 1f),
                sym('"', null, chars("\u201C\u201D\u00AB\u00BB"), 1f),
                sym('\'', null, chars("\u2018\u2019`"), 1f),
                sym(':', null, null, 1f),
                sym(';', null, null, 1f),
                sym('!', null, chars("\u00A1"), 1f),
                sym('?', null, chars("\u00BF"), 1f),
                mod(KEYCODE_DELETE, "", 1.5f, true),
        }, 0f);

        KeyRow row4;
        if (emojiKeyEnabled) {
            row4 = new KeyRow(new KeySpec[]{
                    mod(KEYCODE_MODE_ALPHA, "ABC", 1.4f, false),
                    emojiCommaKey(',', ",", 1.3f, scriptPopupLabel),
                    space(4.7f),
                    sym('.', null, chars("\u2026"), 1.0f),
                    action(KEYCODE_ENTER, enterLabel, 1.6f),
            }, 0f);
        } else {
            row4 = new KeyRow(new KeySpec[]{
                    mod(KEYCODE_MODE_ALPHA, "ABC", 1.4f, false),
                    sym(',', null, null, 1.0f),
                    space(5.0f),
                    sym('.', null, chars("\u2026"), 1.0f),
                    action(KEYCODE_ENTER, enterLabel, 1.6f),
            }, 0f);
        }

        return new KeyboardSpec(MODE_SYMBOLS_1, VARIANT_NORMAL, new KeyRow[]{row1, row2, row3, row4});
    }

    private static KeyboardSpec buildSymbols2(
            String enterLabel, boolean emojiKeyEnabled, String scriptPopupLabel) {
        KeyRow row1 = new KeyRow(new KeySpec[]{
                sym('~', null, null, 1f),
                sym('`', null, null, 1f),
                sym('|', null, null, 1f),
                sym('\u2022', null, null, 1f),
                sym('\u221A', null, null, 1f),
                sym('\u03C0', null, null, 1f),
                sym('\u00F7', null, null, 1f),
                sym('\u00D7', null, null, 1f),
                sym('\u00B6', null, null, 1f),
                sym('\u2206', null, null, 1f),
        }, 0f);

        // Modern currencies supported by NeoticaUI NotoSansFallback-Regular.ttf
        KeyRow row2 = new KeyRow(new KeySpec[]{
                sym('\u20B9', null, null, 1f), // ₹ Indian Rupee
                sym('\u20BF', null, null, 1f), // ₿ Bitcoin
                sym('\u20BD', null, null, 1f), // ₽ Russian Ruble
                sym('\u20BA', null, null, 1f), // ₺ Turkish Lira
                sym('\u20AC', null, null, 1f), // € Euro
                sym('\u00A3', null, null, 1f), // £ Pound
                sym('\u00A5', null, null, 1f), // ¥ Yen
                sym('\u00A2', null, null, 1f), // ¢ Cent
                sym('^', null, null, 1f),
                sym('\u00B0', null, null, 1f),
        }, 0f);

        KeyRow row3 = new KeyRow(new KeySpec[]{
                symbolsKey(1.5f, emojiKeyEnabled, scriptPopupLabel),
                sym('=', null, chars("\u2260\u2248"), 1f),
                sym('{', null, null, 1f),
                sym('}', null, null, 1f),
                sym('\\', null, null, 1f),
                sym('%', null, chars("\u2030"), 1f),
                sym('\u00A9', null, null, 1f),
                sym('\u00AE', null, chars("\u2122"), 1f),
                mod(KEYCODE_DELETE, "", 1.5f, true),
        }, 0f);

        KeyRow row4 = new KeyRow(new KeySpec[]{
                mod(KEYCODE_MODE_ALPHA, "ABC", 1.4f, false),
                sym('<', null, chars("\u2264"), 1.0f),
                sym('>', null, chars("\u2265"), 1.0f),
                space(3.0f),
                sym('[', null, null, 1.0f),
                sym(']', null, null, 1.0f),
                action(KEYCODE_ENTER, enterLabel, 1.6f),
        }, 0f);

        return new KeyboardSpec(MODE_SYMBOLS_2, VARIANT_NORMAL, new KeyRow[]{row1, row2, row3, row4});
    }

    private static KeyboardSpec buildNumpad(String enterLabel) {
        KeyRow row1 = new KeyRow(new KeySpec[]{
                sym('1', null, null, 1f),
                sym('2', null, null, 1f),
                sym('3', null, null, 1f),
                sym('-', null, chars("+"), 1f),
        }, 0f);

        KeyRow row2 = new KeyRow(new KeySpec[]{
                sym('4', null, null, 1f),
                sym('5', null, null, 1f),
                sym('6', null, null, 1f),
                space(1f),
        }, 0f);

        KeyRow row3 = new KeyRow(new KeySpec[]{
                sym('7', null, null, 1f),
                sym('8', null, null, 1f),
                sym('9', null, null, 1f),
                mod(KEYCODE_DELETE, "", 1f, true),
        }, 0f);

        KeyRow row4 = new KeyRow(new KeySpec[]{
                sym(',', null, chars(";:"), 1f),
                sym('0', "+", chars("+"), 1f),
                sym('.', null, chars(","), 1f),
                action(KEYCODE_ENTER, enterLabel, 1f),
        }, 0f);

        return new KeyboardSpec(MODE_NUMBER, VARIANT_NORMAL, new KeyRow[]{row1, row2, row3, row4});
    }

    private static KeyboardSpec buildPhone(String enterLabel) {
        KeyRow row1 = new KeyRow(new KeySpec[]{
                sym('1', null, null, 1f),
                sym('2', "ABC", null, 1f),
                sym('3', "DEF", null, 1f),
                sym('-', null, chars("()"), 1f),
        }, 0f);

        KeyRow row2 = new KeyRow(new KeySpec[]{
                sym('4', "GHI", null, 1f),
                sym('5', "JKL", null, 1f),
                sym('6', "MNO", null, 1f),
                space(1f),
        }, 0f);

        KeyRow row3 = new KeyRow(new KeySpec[]{
                sym('7', "PQRS", null, 1f),
                sym('8', "TUV", null, 1f),
                sym('9', "WXYZ", null, 1f),
                mod(KEYCODE_DELETE, "", 1f, true),
        }, 0f);

        KeyRow row4 = new KeyRow(new KeySpec[]{
                sym('*', null, chars(","), 1f),
                sym('0', "+", chars("+"), 1f),
                sym('#', null, chars(";"), 1f),
                action(KEYCODE_ENTER, enterLabel, 1f),
        }, 0f);

        return new KeyboardSpec(MODE_PHONE, VARIANT_NORMAL, new KeyRow[]{row1, row2, row3, row4});
    }

    /** Letter key with Gboard-style symbol hint (top-right) and long-press popup list. */
    private static KeySpec alpha(char ch, String symbolHint, String[] popups) {
        String lower = String.valueOf(ch);
        String upper = String.valueOf(Character.toUpperCase(ch));
        return new KeySpec(ch, lower, upper, null, false, symbolHint, popups,
                null, 1.0f, TYPE_CHAR, false, false);
    }

    private static KeySpec sym(char ch, String hint, String[] popups, float weight) {
        String s = String.valueOf(ch);
        return new KeySpec(ch, s, null, hint, popups, null, weight, TYPE_CHAR, false);
    }

    private static KeySpec strKey(String text, String[] popups, float weight) {
        return new KeySpec(KEYCODE_COMMIT_STRING, text, null, null, popups, text, weight, TYPE_MODIFIER, false);
    }

    private static KeySpec mod(int code, String label, float weight, boolean repeatable) {
        return new KeySpec(code, label, null, null, null, null, weight, TYPE_MODIFIER, repeatable);
    }

    private static KeySpec action(int code, String label, float weight) {
        return new KeySpec(code, label, null, null, null, null, weight, TYPE_ACTION, false);
    }

    private static KeySpec space(float weight) {
        return new KeySpec(KEYCODE_SPACE, "", null, null, null, null, weight, TYPE_SPACE, false);
    }

    private static String[] chars(String s) {
        String[] out = new String[s.length()];
        for (int i = 0; i < s.length(); i++) {
            out[i] = String.valueOf(s.charAt(i));
        }
        return out;
    }
}
