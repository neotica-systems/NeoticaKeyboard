package id.neotica.keyboard;

import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.inputmethodservice.InputMethodService;
import android.media.AudioManager;
import android.os.SystemClock;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.FrameLayout;

import id.neotica.keyboard.input.FhltrComposer;
import id.neotica.keyboard.input.ShiftStateController;
import id.neotica.keyboard.input.TextDeletionHelper;
import id.neotica.keyboard.layout.EmojiCatalog;
import id.neotica.keyboard.layout.FhltrGlyphs;
import id.neotica.keyboard.layout.KeyboardLayouts;
import id.neotica.keyboard.settings.KeyboardPrefs;
import id.neotica.keyboard.settings.KeyboardSettingsActivity;
import id.neotica.keyboard.view.EmojiPickerView;
import id.neotica.keyboard.view.KeyboardTheme;
import id.neotica.keyboard.view.NeoticaKeyboardView;

/**
 * Official standalone Android InputMethodService for the Neotica Retro Ecosystem.
 *
 * <p>Compatible with Android 1.6 Donut (API 4) through modern Android (targetSdk 24),
 * with zero external runtime dependencies, custom Canvas keyboard, FH-LTR 2016 abugida
 * script support, Emoji 17.0 picker, and UTF-16 surrogate-pair-safe text editing.
 */
public final class NeoticaImeService extends InputMethodService
        implements NeoticaKeyboardView.OnKeyboardActionListener,
        EmojiPickerView.OnEmojiActionListener {

    private static final int CAPS_MODE_FLAGS =
            InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                    | InputType.TYPE_TEXT_FLAG_CAP_WORDS
                    | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES;

    private KeyboardPrefs prefs;
    private AudioManager audioManager;
    private final ShiftStateController shiftController = new ShiftStateController();

    private FrameLayout rootContainer;
    private NeoticaKeyboardView keyboardView;
    private EmojiPickerView emojiPickerView;

    private int activeScriptMode = KeyboardLayouts.MODE_QWERTY;
    private int currentMode = KeyboardLayouts.MODE_QWERTY;
    private int currentVariant = KeyboardLayouts.VARIANT_NORMAL;
    private int currentInputType = 0;
    private int currentImeOptions = 0;
    private String currentEnterLabel = "\u21B5";
    private boolean emojiVisible = false;

    private boolean autoCapEnabled = true;
    private boolean soundEnabled = false;
    private boolean fhltrEnabled = true;

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = new KeyboardPrefs(this);
        try {
            audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        } catch (RuntimeException ignored) {
            audioManager = null;
        }
    }

    @Override
    public View onCreateInputView() {
        rootContainer = new FrameLayout(this);

        keyboardView = new NeoticaKeyboardView(this);
        keyboardView.setOnKeyboardActionListener(this);

        emojiPickerView = new EmojiPickerView(this);
        emojiPickerView.setOnEmojiActionListener(this);
        emojiPickerView.setVisibility(View.GONE);

        rootContainer.addView(keyboardView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.FILL_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT));
        rootContainer.addView(emojiPickerView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.FILL_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT));

        reloadPreferences();
        applyCurrentLayout();
        return rootContainer;
    }

    @Override
    public void onStartInput(EditorInfo attribute, boolean restarting) {
        super.onStartInput(attribute, restarting);
        currentInputType = attribute != null ? attribute.inputType : 0;
        currentImeOptions = attribute != null ? attribute.imeOptions : 0;
        int resolvedMode = KeyboardLayouts.resolveModeForInputType(currentInputType);
        currentVariant = KeyboardLayouts.resolveVariantForInputType(currentInputType);
        if (resolvedMode == KeyboardLayouts.MODE_QWERTY
                && currentVariant == KeyboardLayouts.VARIANT_NORMAL
                && fhltrEnabled
                && activeScriptMode == KeyboardLayouts.MODE_FHLTR) {
            currentMode = KeyboardLayouts.MODE_FHLTR;
        } else {
            currentMode = resolvedMode;
        }
        currentEnterLabel = KeyboardLayouts.resolveEnterLabel(currentImeOptions);
        emojiVisible = false;
        shiftController.reset();
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        reloadPreferences();
        if (!fhltrEnabled && currentMode == KeyboardLayouts.MODE_FHLTR) {
            activeScriptMode = KeyboardLayouts.MODE_QWERTY;
            currentMode = KeyboardLayouts.MODE_QWERTY;
        }
        showKeyboardPanel();
        applyCurrentLayout();
        updateAutoCapitalization();
    }

    @Override
    public void onWindowShown() {
        super.onWindowShown();
        reloadPreferences();
        if (!fhltrEnabled && currentMode == KeyboardLayouts.MODE_FHLTR) {
            activeScriptMode = KeyboardLayouts.MODE_QWERTY;
            currentMode = KeyboardLayouts.MODE_QWERTY;
        }
        applyCurrentLayout();
    }

    @Override
    public void onFinishInputView(boolean finishingInput) {
        super.onFinishInputView(finishingInput);
        if (keyboardView != null) {
            keyboardView.dismissPopups();
        }
        if (emojiPickerView != null) {
            emojiPickerView.stopRepeats();
        }
    }

    @Override
    public void onUpdateSelection(
            int oldSelStart,
            int oldSelEnd,
            int newSelStart,
            int newSelEnd,
            int candidatesStart,
            int candidatesEnd) {
        super.onUpdateSelection(
                oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd);
        if (currentMode == KeyboardLayouts.MODE_QWERTY && !emojiVisible) {
            updateAutoCapitalization();
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (keyboardView != null) {
            keyboardView.dismissPopups();
            keyboardView.requestLayout();
        }
        if (emojiPickerView != null && keyboardView != null) {
            emojiPickerView.setTargetHeightPx(keyboardView.computeDesiredHeightPx());
        }
    }

    @Override
    public boolean onEvaluateFullscreenMode() {
        // Keep compact non-fullscreen IME on HVGA portrait and landscape so users can
        // see the target text field directly on 320x480 screens.
        return false;
    }

    private void reloadPreferences() {
        if (prefs == null) {
            prefs = new KeyboardPrefs(this);
        }
        KeyboardTheme theme = KeyboardTheme.forLight(prefs.isLightTheme());
        autoCapEnabled = prefs.isAutoCapEnabled();
        soundEnabled = prefs.isSoundOnKeypressEnabled();
        fhltrEnabled = prefs.isFhltrEnabled();

        if (keyboardView != null) {
            keyboardView.setTheme(theme);
            keyboardView.setKeyPreviewEnabled(prefs.isKeyPreviewEnabled());
        }
        if (emojiPickerView != null) {
            emojiPickerView.setTheme(theme);
            emojiPickerView.setRecentEmojis(prefs.getRecentEmojis());
        }
    }

    private void applyCurrentLayout() {
        if (keyboardView == null) {
            return;
        }
        keyboardView.setKeyboardSpec(
                KeyboardLayouts.build(currentMode, currentVariant, currentEnterLabel, fhltrEnabled));
        keyboardView.setShiftState(shiftController.getState());
        if (emojiPickerView != null) {
            emojiPickerView.setTargetHeightPx(keyboardView.computeDesiredHeightPx());
        }
    }

    private void showKeyboardPanel() {
        emojiVisible = false;
        if (emojiPickerView != null) {
            emojiPickerView.stopRepeats();
            emojiPickerView.setVisibility(View.GONE);
        }
        if (keyboardView != null) {
            keyboardView.setVisibility(View.VISIBLE);
        }
    }

    private void showEmojiPanel() {
        emojiVisible = true;
        if (keyboardView != null) {
            keyboardView.dismissPopups();
            int heightPx = keyboardView.getHeight();
            if (heightPx <= 0) {
                heightPx = keyboardView.computeDesiredHeightPx();
            }
            if (emojiPickerView != null) {
                emojiPickerView.setTargetHeightPx(heightPx);
            }
            keyboardView.setVisibility(View.GONE);
        }
        if (emojiPickerView != null) {
            emojiPickerView.setRecentEmojis(prefs.getRecentEmojis());
            emojiPickerView.openDefaultCategory();
            emojiPickerView.setVisibility(View.VISIBLE);
        }
    }

    private void updateAutoCapitalization() {
        if (currentMode != KeyboardLayouts.MODE_QWERTY) {
            return;
        }
        int capsFlags = currentInputType & CAPS_MODE_FLAGS;
        int capsMode = 0;
        if (autoCapEnabled && capsFlags != 0) {
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) {
                try {
                    capsMode = ic.getCursorCapsMode(capsFlags);
                } catch (RuntimeException ignored) {
                    capsMode = 0;
                }
            }
        }
        int newState = shiftController.updateAutoCap(capsMode, autoCapEnabled);
        if (keyboardView != null) {
            keyboardView.setShiftState(newState);
        }
    }

    private void playClickSound(int primaryCode) {
        if (!soundEnabled || audioManager == null) {
            return;
        }
        int sound;
        switch (primaryCode) {
            case KeyboardLayouts.KEYCODE_DELETE:
                sound = AudioManager.FX_KEYPRESS_DELETE;
                break;
            case KeyboardLayouts.KEYCODE_ENTER:
                sound = AudioManager.FX_KEYPRESS_RETURN;
                break;
            case KeyboardLayouts.KEYCODE_SPACE:
                sound = AudioManager.FX_KEYPRESS_SPACEBAR;
                break;
            default:
                sound = AudioManager.FX_KEYPRESS_STANDARD;
                break;
        }
        try {
            audioManager.playSoundEffect(sound);
        } catch (RuntimeException ignored) {
            // Defensively ignore AudioService failures on early boot / headless emulators
        }
    }

    @Override
    public void onPressFeedback(int primaryCode) {
        playClickSound(primaryCode);
    }

    @Override
    public void onKey(int primaryCode, String label) {
        InputConnection ic = getCurrentInputConnection();

        switch (primaryCode) {
            case KeyboardLayouts.KEYCODE_SHIFT: {
                int nextState = shiftController.onShiftPressed(SystemClock.uptimeMillis());
                if (keyboardView != null) {
                    keyboardView.setShiftState(nextState);
                }
                return;
            }

            case KeyboardLayouts.KEYCODE_DELETE:
                TextDeletionHelper.deleteBackward(ic);
                updateAutoCapitalization();
                return;

            case KeyboardLayouts.KEYCODE_ENTER:
                handleEnterKey(ic);
                return;

            case KeyboardLayouts.KEYCODE_MODE_SYMBOLS:
                currentMode = KeyboardLayouts.MODE_SYMBOLS_1;
                applyCurrentLayout();
                return;

            case KeyboardLayouts.KEYCODE_MODE_SYMBOLS_2:
                currentMode = KeyboardLayouts.MODE_SYMBOLS_2;
                applyCurrentLayout();
                return;

            case KeyboardLayouts.KEYCODE_MODE_ALPHA:
                currentMode = (fhltrEnabled && activeScriptMode == KeyboardLayouts.MODE_FHLTR)
                        ? KeyboardLayouts.MODE_FHLTR
                        : KeyboardLayouts.MODE_QWERTY;
                shiftController.reset();
                applyCurrentLayout();
                updateAutoCapitalization();
                return;

            case KeyboardLayouts.KEYCODE_SWITCH_SCRIPT:
                if (currentMode == KeyboardLayouts.MODE_FHLTR) {
                    activeScriptMode = KeyboardLayouts.MODE_QWERTY;
                    currentMode = KeyboardLayouts.MODE_QWERTY;
                } else if (fhltrEnabled) {
                    activeScriptMode = KeyboardLayouts.MODE_FHLTR;
                    currentMode = KeyboardLayouts.MODE_FHLTR;
                }
                shiftController.reset();
                applyCurrentLayout();
                updateAutoCapitalization();
                return;

            case KeyboardLayouts.KEYCODE_EMOJI:
                showEmojiPanel();
                return;

            case KeyboardLayouts.KEYCODE_OPEN_SETTINGS:
                openKeyboardSettings();
                return;

            case KeyboardLayouts.KEYCODE_SPACE:
                if (ic != null) {
                    ic.commitText(" ", 1);
                }
                if (currentMode == KeyboardLayouts.MODE_QWERTY) {
                    updateAutoCapitalization();
                }
                return;

            default:
                break;
        }

        if (ic == null) {
            return;
        }

        if (currentMode == KeyboardLayouts.MODE_FHLTR && FhltrGlyphs.isFhltrCodePoint(primaryCode)) {
            CharSequence before = null;
            try {
                before = ic.getTextBeforeCursor(2, 0);
            } catch (RuntimeException ignored) {
                before = null;
            }
            FhltrComposer.CommitAction action =
                    FhltrComposer.composeKey(primaryCode, shiftController.isShifted(), before);
            FhltrComposer.apply(ic, action);
            int nextState = shiftController.onCharacterCommitted();
            if (keyboardView != null) {
                keyboardView.setShiftState(nextState);
            }
            return;
        }

        String textToCommit = (label != null && label.length() > 0)
                ? label
                : new String(Character.toChars(primaryCode));
        ic.commitText(textToCommit, 1);

        if (currentMode == KeyboardLayouts.MODE_QWERTY) {
            if (textToCommit.length() == 1 && Character.isLetter(textToCommit.charAt(0))) {
                int nextState = shiftController.onCharacterCommitted();
                if (keyboardView != null) {
                    keyboardView.setShiftState(nextState);
                }
            }
            updateAutoCapitalization();
        }
    }

    @Override
    public void onText(String text) {
        if (text == null || text.length() == 0) {
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            ic.commitText(text, 1);
        }
        if (currentMode == KeyboardLayouts.MODE_QWERTY || currentMode == KeyboardLayouts.MODE_FHLTR) {
            int nextState = shiftController.onCharacterCommitted();
            if (keyboardView != null) {
                keyboardView.setShiftState(nextState);
            }
            if (currentMode == KeyboardLayouts.MODE_QWERTY) {
                updateAutoCapitalization();
            }
        }
    }

    private void handleEnterKey(InputConnection ic) {
        if (ic == null) {
            return;
        }
        int action = KeyboardLayouts.resolveEnterAction(currentImeOptions);
        if (action != EditorInfo.IME_ACTION_NONE) {
            boolean handled = ic.performEditorAction(action);
            if (handled) {
                return;
            }
        }
        if ((currentInputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0) {
            ic.commitText("\n", 1);
            updateAutoCapitalization();
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);
        }
    }

    @Override
    public void onEmojiSelected(int codePoint) {
        playClickSound(0);
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            ic.commitText(EmojiCatalog.toEmojiString(codePoint), 1);
        }
        if (prefs != null) {
            prefs.recordRecentEmoji(codePoint);
            if (emojiPickerView != null) {
                emojiPickerView.setRecentEmojis(prefs.getRecentEmojis());
            }
        }
    }

    @Override
    public void onBackspace() {
        playClickSound(KeyboardLayouts.KEYCODE_DELETE);
        TextDeletionHelper.deleteBackward(getCurrentInputConnection());
    }

    @Override
    public void onBackToKeyboard() {
        playClickSound(0);
        showKeyboardPanel();
        updateAutoCapitalization();
    }

    private void openKeyboardSettings() {
        if (keyboardView != null) {
            keyboardView.dismissPopups();
        }
        try {
            Intent intent = new Intent(this, KeyboardSettingsActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (RuntimeException ignored) {
            // Defensive guard if Settings activity cannot be launched
        }
    }
}
