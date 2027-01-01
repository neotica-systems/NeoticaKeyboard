package id.neotica.keyboard.settings;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

import id.neotica.keyboard.BuildConfig;
import id.neotica.keyboard.R;
import id.neotica.keyboard.input.EmojiSkinToneSupport;
import id.neotica.keyboard.layout.EmojiSkinTones;
import id.neotica.keyboard.view.KeyboardTheme;

/**
 * Lightweight settings screen for Neotica Keyboard, launched from
 * Android Settings -> Language & keyboard -> Neotica Keyboard.
 *
 * <p>Uses pure API 4 widgets styled in Neotica Indigo so it looks consistent
 * from Android 1.6 Donut through modern Android without AndroidX dependencies.
 */
public final class KeyboardSettingsActivity extends Activity {

    private KeyboardPrefs prefs;
    private TextView themeValueView;
    private CheckBox keyPreviewBox;
    private CheckBox autoCapBox;
    private CheckBox soundBox;
    private CheckBox vibrateBox;
    private CheckBox fhltrBox;
    private CheckBox launcherIconBox;
    private CheckBox numberRowBox;
    private CheckBox numberRowPasswordsBox;
    private CheckBox emojiKeyBox;
    private CheckBox fhltrLatinHintsBox;
    private TextView emojiSkinToneValueView;
    private CheckBox doubleSpaceBox;
    private CheckBox autoSpaceBox;
    private CheckBox longPressSymbolsBox;
    private CheckBox autoSwitchApostropheBox;
    private SeekBar longPressDelaySeekBar;
    private TextView longPressDelayValueView;
    private float density;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new KeyboardPrefs(this);
        density = getResources().getDisplayMetrics().density;

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(getResources().getColor(R.color.neotica_bg));
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);

        // Header
        TextView title = new TextView(this);
        title.setText(R.string.app_name);
        title.setTextColor(getResources().getColor(R.color.neotica_text_primary));
        title.setTextSize(20f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText(getString(R.string.settings_subtitle) + " \u2022 v" + BuildConfig.VERSION_NAME);
        subtitle.setTextColor(getResources().getColor(R.color.neotica_text_hint));
        subtitle.setTextSize(12f);
        subtitle.setPadding(0, dp(2), 0, dp(12));
        root.addView(subtitle);

        // Accent divider
        View divider = new View(this);
        divider.setBackgroundColor(getResources().getColor(R.color.neotica_accent));
        LinearLayout.LayoutParams divParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, Math.max(1, dp(1)));
        divParams.bottomMargin = dp(14);
        root.addView(divider, divParams);

        // Theme toggle row
        LinearLayout themeCard = createCardRow();
        LinearLayout themeTextCol = createTextColumn();
        TextView themeTitle = createRowTitle(getString(R.string.pref_theme_title));
        themeValueView = createRowSummary(getThemeLabel());
        themeTextCol.addView(themeTitle);
        themeTextCol.addView(themeValueView);
        themeCard.addView(themeTextCol);

        TextView themeChip = new TextView(this);
        themeChip.setText("\u21C4");
        themeChip.setTextColor(getResources().getColor(R.color.neotica_accent_hi));
        themeChip.setTextSize(18f);
        themeChip.setPadding(dp(10), 0, dp(4), 0);
        themeCard.addView(themeChip);

        themeCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String current = getEffectiveTheme();
                String next;
                if (KeyboardPrefs.THEME_INDIGO.equals(current)) {
                    next = KeyboardPrefs.THEME_LIGHT;
                } else if (KeyboardPrefs.THEME_LIGHT.equals(current)) {
                    next = KeyboardTheme.isDynamicSupported(KeyboardSettingsActivity.this)
                            ? KeyboardPrefs.THEME_MATERIAL_YOU
                            : KeyboardPrefs.THEME_INDIGO;
                } else {
                    next = KeyboardPrefs.THEME_INDIGO;
                }
                prefs.setTheme(next);
                themeValueView.setText(getThemeLabel());
            }
        });
        root.addView(themeCard, cardLayoutParams());

        // Key preview toggle
        keyPreviewBox = addToggleRow(
                root,
                getString(R.string.pref_key_preview_title),
                getString(R.string.pref_key_preview_summary),
                prefs.isKeyPreviewEnabled(),
                new ToggleCallback() {
                    @Override
                    public void onChanged(boolean checked) {
                        prefs.setKeyPreviewEnabled(checked);
                    }
                });

        // Auto-capitalization toggle
        autoCapBox = addToggleRow(
                root,
                getString(R.string.pref_auto_cap_title),
                getString(R.string.pref_auto_cap_summary),
                prefs.isAutoCapEnabled(),
                new ToggleCallback() {
                    @Override
                    public void onChanged(boolean checked) {
                        prefs.setAutoCapEnabled(checked);
                    }
                });

        // Sound on keypress toggle
        soundBox = addToggleRow(
                root,
                getString(R.string.pref_sound_title),
                getString(R.string.pref_sound_summary),
                prefs.isSoundOnKeypressEnabled(),
                new ToggleCallback() {
                    @Override
                    public void onChanged(boolean checked) {
                        prefs.setSoundOnKeypressEnabled(checked);
                    }
                });

        // Dedicated toggle to show/hide the FH switch button on the keyboard
        fhltrBox = addToggleRow(
                root,
                getString(R.string.pref_fhltr_title),
                getString(R.string.pref_fhltr_summary),
                prefs.isFhltrEnabled(),
                new ToggleCallback() {
                    @Override
                    public void onChanged(boolean checked) {
                        prefs.setFhltrEnabled(checked);
                    }
                });

        // Dedicated toggle to show/hide Neotica Keyboard app icon on Home screen
        boolean iconVisible = LauncherIconHelper.isLauncherIconVisible(this);
        prefs.setShowLauncherIcon(iconVisible);
        launcherIconBox = addToggleRow(
                root,
                getString(R.string.pref_launcher_icon_title),
                getString(R.string.pref_launcher_icon_summary),
                iconVisible,
                new ToggleCallback() {
                    @Override
                    public void onChanged(boolean checked) {
                        prefs.setShowLauncherIcon(checked);
                        LauncherIconHelper.setLauncherIconVisible(KeyboardSettingsActivity.this, checked);
                    }
                });

        // Layout section
        addSectionHeader(root, getString(R.string.settings_section_layout));
        numberRowBox = addToggleRow(
                root,
                getString(R.string.pref_number_row_title),
                getString(R.string.pref_number_row_summary),
                prefs.isNumberRowEnabled(),
                new ToggleCallback() {
                    @Override
                    public void onChanged(boolean checked) {
                        prefs.setNumberRowEnabled(checked);
                    }
                });
        numberRowPasswordsBox = addToggleRow(
                root,
                getString(R.string.pref_number_row_passwords_title),
                getString(R.string.pref_number_row_passwords_summary),
                prefs.isNumberRowForPasswordsEnabled(),
                new ToggleCallback() {
                    @Override
                    public void onChanged(boolean checked) {
                        prefs.setNumberRowForPasswordsEnabled(checked);
                    }
                });
        emojiKeyBox = addToggleRow(
                root,
                getString(R.string.pref_emoji_key_title),
                getString(R.string.pref_emoji_key_summary),
                prefs.isEmojiKeyEnabled(),
                new ToggleCallback() {
                    @Override
                    public void onChanged(boolean checked) {
                        prefs.setEmojiKeyEnabled(checked);
                    }
                });
        fhltrLatinHintsBox = addToggleRow(
                root,
                getString(R.string.pref_fhltr_latin_hints_title),
                getString(R.string.pref_fhltr_latin_hints_summary),
                prefs.isFhltrLatinHintsEnabled(),
                new ToggleCallback() {
                    @Override
                    public void onChanged(boolean checked) {
                        prefs.setFhltrLatinHintsEnabled(checked);
                    }
                });
        if (EmojiSkinToneSupport.isSupported(this)) {
            LinearLayout skinToneCard = createCardRow();
            LinearLayout skinToneTextCol = createTextColumn();
            skinToneTextCol.addView(createRowTitle(getString(R.string.pref_emoji_skin_tone_title)));
            emojiSkinToneValueView = createRowSummary(getSkinToneLabel());
            skinToneTextCol.addView(emojiSkinToneValueView);
            skinToneCard.addView(skinToneTextCol);

            TextView skinToneChip = new TextView(this);
            skinToneChip.setText("\u21C4");
            skinToneChip.setTextColor(getResources().getColor(R.color.neotica_accent_hi));
            skinToneChip.setTextSize(18f);
            skinToneChip.setPadding(dp(10), 0, dp(4), 0);
            skinToneCard.addView(skinToneChip);

            skinToneCard.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    int next = (prefs.getEmojiSkinTone() + 1) % EmojiSkinTones.TONE_COUNT;
                    prefs.setEmojiSkinTone(next);
                    emojiSkinToneValueView.setText(getSkinToneLabel());
                }
            });
            root.addView(skinToneCard, cardLayoutParams());
        }

        // Feedback section
        addSectionHeader(root, getString(R.string.settings_section_feedback));
        vibrateBox = addToggleRow(
                root,
                getString(R.string.pref_vibrate_title),
                getString(R.string.pref_vibrate_summary),
                prefs.isVibrateOnKeypressEnabled(),
                new ToggleCallback() {
                    @Override
                    public void onChanged(boolean checked) {
                        prefs.setVibrateOnKeypressEnabled(checked);
                    }
                });

        // Shortcuts section
        addSectionHeader(root, getString(R.string.settings_section_shortcuts));
        doubleSpaceBox = addToggleRow(
                root,
                getString(R.string.pref_double_space_title),
                getString(R.string.pref_double_space_summary),
                prefs.isDoubleSpacePeriodEnabled(),
                new ToggleCallback() {
                    @Override
                    public void onChanged(boolean checked) {
                        prefs.setDoubleSpacePeriodEnabled(checked);
                    }
                });
        autoSpaceBox = addToggleRow(
                root,
                getString(R.string.pref_auto_space_title),
                getString(R.string.pref_auto_space_summary),
                prefs.isAutoSpacePunctuationEnabled(),
                new ToggleCallback() {
                    @Override
                    public void onChanged(boolean checked) {
                        prefs.setAutoSpacePunctuationEnabled(checked);
                    }
                });
        longPressSymbolsBox = addToggleRow(
                root,
                getString(R.string.pref_long_press_symbols_title),
                getString(R.string.pref_long_press_symbols_summary),
                prefs.isTouchAndHoldSymbolsEnabled(),
                new ToggleCallback() {
                    @Override
                    public void onChanged(boolean checked) {
                        prefs.setTouchAndHoldSymbolsEnabled(checked);
                    }
                });
        autoSwitchApostropheBox = addToggleRow(
                root,
                getString(R.string.pref_auto_switch_apostrophe_title),
                getString(R.string.pref_auto_switch_apostrophe_summary),
                prefs.isAutoSwitchAfterApostropheEnabled(),
                new ToggleCallback() {
                    @Override
                    public void onChanged(boolean checked) {
                        prefs.setAutoSwitchAfterApostropheEnabled(checked);
                    }
                });

        // Long-press delay slider (applies to symbol, emoji, and settings long-press popups)
        LinearLayout delayRow = createCardRow();
        LinearLayout delayTextCol = createTextColumn();
        delayTextCol.addView(createRowTitle(getString(R.string.pref_long_press_delay_title)));
        longPressDelayValueView = createRowSummary(getString(
                R.string.pref_long_press_delay_value, prefs.getLongPressDelayMs()));
        delayTextCol.addView(longPressDelayValueView);
        delayRow.addView(delayTextCol);
        longPressDelaySeekBar = new SeekBar(this);
        longPressDelaySeekBar.setMax(
                KeyboardPrefs.MAX_LONG_PRESS_DELAY_MS - KeyboardPrefs.MIN_LONG_PRESS_DELAY_MS);
        longPressDelaySeekBar.setProgress(
                prefs.getLongPressDelayMs() - KeyboardPrefs.MIN_LONG_PRESS_DELAY_MS);
        longPressDelaySeekBar.setFocusable(false);
        longPressDelaySeekBar.setMinimumWidth(dp(110));
        longPressDelaySeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int delay = KeyboardPrefs.MIN_LONG_PRESS_DELAY_MS + progress;
                prefs.setLongPressDelayMs(delay);
                longPressDelayValueView.setText(getString(
                        R.string.pref_long_press_delay_value, prefs.getLongPressDelayMs()));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        delayRow.addView(longPressDelaySeekBar, new LinearLayout.LayoutParams(
                dp(120), LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(delayRow, cardLayoutParams());

        // Check for updates via HoloMarket External Intent API
        LinearLayout updateCard = createCardRow();
        LinearLayout updateTextCol = createTextColumn();
        updateTextCol.addView(createRowTitle(getString(R.string.pref_check_update_title)));
        updateTextCol.addView(createRowSummary(getString(R.string.pref_check_update_summary)));
        updateCard.addView(updateTextCol);

        TextView updateArrow = new TextView(this);
        updateArrow.setText("\u2197");
        updateArrow.setTextColor(getResources().getColor(R.color.neotica_accent_hi));
        updateArrow.setTextSize(18f);
        updateArrow.setPadding(dp(10), 0, dp(4), 0);
        updateCard.addView(updateArrow);

        updateCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean launched = HoloMarketUpdateHelper.openAppInHoloMarket(KeyboardSettingsActivity.this);
                if (!launched) {
                    Toast.makeText(
                            KeyboardSettingsActivity.this,
                            R.string.pref_check_update_no_holomarket,
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
        root.addView(updateCard, cardLayoutParams());

        // Live test typing area
        TextView testHeading = new TextView(this);
        testHeading.setText(R.string.settings_test_heading);
        testHeading.setTextColor(getResources().getColor(R.color.neotica_text_secondary));
        testHeading.setTextSize(13f);
        testHeading.setTypeface(Typeface.DEFAULT_BOLD);
        testHeading.setPadding(dp(2), dp(12), 0, dp(6));
        root.addView(testHeading);

        EditText testInput = new EditText(this);
        testInput.setHint(R.string.settings_test_hint);
        testInput.setHintTextColor(getResources().getColor(R.color.neotica_text_hint));
        testInput.setTextColor(getResources().getColor(R.color.neotica_text_primary));
        testInput.setTextSize(16f);
        try {
            Typeface fhltrFace = Typeface.createFromAsset(getAssets(), "fonts/FHLTR-Regular.ttf");
            if (fhltrFace != null) {
                testInput.setTypeface(fhltrFace);
            }
        } catch (RuntimeException ignored) {
            // Fall back to default system typeface if asset loading fails
        }
        testInput.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                        | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        testInput.setMinLines(2);
        testInput.setGravity(Gravity.TOP | Gravity.LEFT);
        testInput.setBackgroundResource(R.drawable.bg_settings_input);
        testInput.setPadding(dp(12), dp(10), dp(12), dp(10));
        root.addView(testInput, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        scroll.addView(root, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.FILL_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (prefs != null) {
            themeValueView.setText(getThemeLabel());
            keyPreviewBox.setChecked(prefs.isKeyPreviewEnabled());
            autoCapBox.setChecked(prefs.isAutoCapEnabled());
            soundBox.setChecked(prefs.isSoundOnKeypressEnabled());
            fhltrBox.setChecked(prefs.isFhltrEnabled());
            launcherIconBox.setChecked(LauncherIconHelper.isLauncherIconVisible(this));
            numberRowBox.setChecked(prefs.isNumberRowEnabled());
            numberRowPasswordsBox.setChecked(prefs.isNumberRowForPasswordsEnabled());
            emojiKeyBox.setChecked(prefs.isEmojiKeyEnabled());
            fhltrLatinHintsBox.setChecked(prefs.isFhltrLatinHintsEnabled());
            if (emojiSkinToneValueView != null) {
                emojiSkinToneValueView.setText(getSkinToneLabel());
            }
            vibrateBox.setChecked(prefs.isVibrateOnKeypressEnabled());
            doubleSpaceBox.setChecked(prefs.isDoubleSpacePeriodEnabled());
            autoSpaceBox.setChecked(prefs.isAutoSpacePunctuationEnabled());
            longPressSymbolsBox.setChecked(prefs.isTouchAndHoldSymbolsEnabled());
            autoSwitchApostropheBox.setChecked(prefs.isAutoSwitchAfterApostropheEnabled());
            longPressDelaySeekBar.setProgress(
                    prefs.getLongPressDelayMs() - KeyboardPrefs.MIN_LONG_PRESS_DELAY_MS);
            longPressDelayValueView.setText(getString(
                    R.string.pref_long_press_delay_value, prefs.getLongPressDelayMs()));
        }
    }

    /** Stored theme, falling back to Indigo when Material You is unsupported on this device. */
    private String getEffectiveTheme() {
        String stored = prefs.getTheme();
        if (KeyboardPrefs.THEME_MATERIAL_YOU.equals(stored)
                && !KeyboardTheme.isDynamicSupported(this)) {
            return KeyboardPrefs.THEME_INDIGO;
        }
        return stored;
    }

    private void addSectionHeader(LinearLayout parent, String title) {
        TextView header = new TextView(this);
        header.setText(title.toUpperCase(Locale.US));
        header.setTextColor(getResources().getColor(R.color.neotica_accent_hi));
        header.setTextSize(12f);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        header.setPadding(dp(4), dp(10), 0, dp(6));
        parent.addView(header);
    }

    private String getSkinToneLabel() {
        switch (prefs.getEmojiSkinTone()) {
            case 1:
                return getString(R.string.skin_tone_light);
            case 2:
                return getString(R.string.skin_tone_medium_light);
            case 3:
                return getString(R.string.skin_tone_medium);
            case 4:
                return getString(R.string.skin_tone_medium_dark);
            case 5:
                return getString(R.string.skin_tone_dark);
            default:
                return getString(R.string.skin_tone_default);
        }
    }

    private String getThemeLabel() {
        String theme = getEffectiveTheme();
        if (KeyboardPrefs.THEME_LIGHT.equals(theme)) {
            return getString(R.string.pref_theme_light);
        }
        if (KeyboardPrefs.THEME_MATERIAL_YOU.equals(theme)) {
            return getString(R.string.pref_theme_material_you);
        }
        return getString(R.string.pref_theme_indigo);
    }

    private interface ToggleCallback {
        void onChanged(boolean checked);
    }

    private CheckBox addToggleRow(
            LinearLayout parent,
            String title,
            String summary,
            boolean initialValue,
            final ToggleCallback callback) {
        LinearLayout row = createCardRow();
        LinearLayout textCol = createTextColumn();
        textCol.addView(createRowTitle(title));
        textCol.addView(createRowSummary(summary));
        row.addView(textCol);

        final CheckBox box = new CheckBox(this);
        box.setChecked(initialValue);
        box.setFocusable(false);
        box.setClickable(false);
        row.addView(box);

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean next = !box.isChecked();
                box.setChecked(next);
                callback.onChanged(next);
            }
        });
        parent.addView(row, cardLayoutParams());
        return box;
    }

    private LinearLayout createCardRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.bg_settings_card);
        int hPad = dp(12);
        int vPad = dp(11);
        row.setPadding(hPad, vPad, hPad, vPad);
        row.setClickable(true);
        row.setFocusable(true);
        return row;
    }

    private LinearLayout createTextColumn() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.rightMargin = dp(8);
        col.setLayoutParams(lp);
        return col;
    }

    private TextView createRowTitle(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(getResources().getColor(R.color.neotica_text_primary));
        tv.setTextSize(15f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    private TextView createRowSummary(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(getResources().getColor(R.color.neotica_text_secondary));
        tv.setTextSize(12f);
        tv.setPadding(0, dp(2), 0, 0);
        return tv;
    }

    private LinearLayout.LayoutParams cardLayoutParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        return lp;
    }

    private int dp(int value) {
        return Math.round(value * density);
    }
}
