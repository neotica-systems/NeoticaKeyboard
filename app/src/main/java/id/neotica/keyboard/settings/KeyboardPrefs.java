package id.neotica.keyboard.settings;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * SharedPreferences wrapper for Neotica Keyboard settings and persisted Emoji Recents.
 * Uses {@link SharedPreferences.Editor#commit()} (API 1) instead of {@code apply()} (API 9)
 * so it is 100% safe on Android 1.6 (API 4).
 */
public final class KeyboardPrefs {

    public static final String PREFS_NAME = "neotica_keyboard_prefs";

    public static final String KEY_THEME = "theme";
    public static final String THEME_INDIGO = "indigo";
    public static final String THEME_LIGHT = "light";
    public static final String THEME_MATERIAL_YOU = "material_you";

    public static final String KEY_FHLTR_LATIN_HINTS = "fhltr_latin_hints";
    public static final String KEY_EMOJI_SKIN_TONE = "emoji_skin_tone";
    public static final int MIN_EMOJI_SKIN_TONE = 0;
    public static final int MAX_EMOJI_SKIN_TONE = 5;
    public static final int DEFAULT_EMOJI_SKIN_TONE = 0;
    public static final String KEY_LONG_PRESS_DELAY_MS = "long_press_delay_ms";
    public static final int MIN_LONG_PRESS_DELAY_MS = 150;
    public static final int MAX_LONG_PRESS_DELAY_MS = 600;
    public static final int DEFAULT_LONG_PRESS_DELAY_MS = 380;

    public static final String KEY_PREVIEW_POPUP = "key_preview_popup";
    public static final String KEY_AUTO_CAP = "auto_capitalization";
    public static final String KEY_SOUND_ON_KEYPRESS = "sound_on_keypress";
    public static final String KEY_VIBRATE_ON_KEYPRESS = "vibrate_on_keypress";
    public static final String KEY_FHLTR_ENABLED = "fhltr_enabled";
    public static final String KEY_SHOW_LAUNCHER_ICON = "show_launcher_icon";
    public static final String KEY_RECENT_EMOJIS = "recent_emojis";
    public static final String KEY_RECENT_EMOJIS_V2 = "recent_emojis_v2";

    public static final String KEY_NUMBER_ROW = "number_row";
    public static final String KEY_NUMBER_ROW_PASSWORDS = "number_row_for_passwords";
    public static final String KEY_EMOJI_KEY = "emoji_key";
    public static final String KEY_DOUBLE_SPACE_PERIOD = "double_space_period";
    public static final String KEY_AUTO_SPACE_PUNCTUATION = "auto_space_punctuation";
    public static final String KEY_LONG_PRESS_SYMBOLS = "long_press_symbols";
    public static final String KEY_AUTO_SWITCH_APOSTROPHE = "auto_switch_apostrophe";

    public static final int MAX_RECENT_EMOJIS = 32;

    private final SharedPreferences prefs;

    public KeyboardPrefs(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public String getTheme() {
        String val = prefs.getString(KEY_THEME, THEME_INDIGO);
        if (THEME_LIGHT.equals(val) || THEME_MATERIAL_YOU.equals(val)) {
            return val;
        }
        return THEME_INDIGO;
    }

    /** True only when the stored theme is the static Light palette (not Material You). */
    public boolean isLightTheme() {
        return THEME_LIGHT.equals(getTheme());
    }

    /** True when Material You is stored; callers must verify dynamic color support. */
    public boolean isMaterialYouTheme() {
        return THEME_MATERIAL_YOU.equals(getTheme());
    }

    public void setTheme(String theme) {
        String normalized;
        if (THEME_LIGHT.equals(theme) || THEME_MATERIAL_YOU.equals(theme)) {
            normalized = theme;
        } else {
            normalized = THEME_INDIGO;
        }
        prefs.edit().putString(KEY_THEME, normalized).commit();
    }

    public boolean isFhltrLatinHintsEnabled() {
        return prefs.getBoolean(KEY_FHLTR_LATIN_HINTS, true);
    }

    public void setFhltrLatinHintsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_FHLTR_LATIN_HINTS, enabled).commit();
    }

    public int getEmojiSkinTone() {
        return clampEmojiSkinTone(
                prefs.getInt(KEY_EMOJI_SKIN_TONE, DEFAULT_EMOJI_SKIN_TONE));
    }

    public void setEmojiSkinTone(int tone) {
        prefs.edit().putInt(KEY_EMOJI_SKIN_TONE, clampEmojiSkinTone(tone)).commit();
    }

    public static int clampEmojiSkinTone(int tone) {
        if (tone < MIN_EMOJI_SKIN_TONE) {
            return MIN_EMOJI_SKIN_TONE;
        }
        if (tone > MAX_EMOJI_SKIN_TONE) {
            return MAX_EMOJI_SKIN_TONE;
        }
        return tone;
    }

    public int getLongPressDelayMs() {
        return clampLongPressDelayMs(
                prefs.getInt(KEY_LONG_PRESS_DELAY_MS, DEFAULT_LONG_PRESS_DELAY_MS));
    }

    public void setLongPressDelayMs(int delayMs) {
        prefs.edit().putInt(KEY_LONG_PRESS_DELAY_MS, clampLongPressDelayMs(delayMs)).commit();
    }

    public static int clampLongPressDelayMs(int delayMs) {
        if (delayMs < MIN_LONG_PRESS_DELAY_MS) {
            return MIN_LONG_PRESS_DELAY_MS;
        }
        if (delayMs > MAX_LONG_PRESS_DELAY_MS) {
            return MAX_LONG_PRESS_DELAY_MS;
        }
        return delayMs;
    }

    public boolean isKeyPreviewEnabled() {
        return prefs.getBoolean(KEY_PREVIEW_POPUP, true);
    }

    public void setKeyPreviewEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_PREVIEW_POPUP, enabled).commit();
    }

    public boolean isAutoCapEnabled() {
        return prefs.getBoolean(KEY_AUTO_CAP, true);
    }

    public void setAutoCapEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_CAP, enabled).commit();
    }

    public boolean isSoundOnKeypressEnabled() {
        return prefs.getBoolean(KEY_SOUND_ON_KEYPRESS, false);
    }

    public void setSoundOnKeypressEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_SOUND_ON_KEYPRESS, enabled).commit();
    }

    public boolean isVibrateOnKeypressEnabled() {
        return prefs.getBoolean(KEY_VIBRATE_ON_KEYPRESS, true);
    }

    public void setVibrateOnKeypressEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_VIBRATE_ON_KEYPRESS, enabled).commit();
    }

    public boolean isNumberRowEnabled() {
        return prefs.getBoolean(KEY_NUMBER_ROW, false);
    }

    public void setNumberRowEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NUMBER_ROW, enabled).commit();
    }

    public boolean isNumberRowForPasswordsEnabled() {
        return prefs.getBoolean(KEY_NUMBER_ROW_PASSWORDS, false);
    }

    public void setNumberRowForPasswordsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NUMBER_ROW_PASSWORDS, enabled).commit();
    }

    public boolean isEmojiKeyEnabled() {
        return prefs.getBoolean(KEY_EMOJI_KEY, true);
    }

    public void setEmojiKeyEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_EMOJI_KEY, enabled).commit();
    }

    public boolean isDoubleSpacePeriodEnabled() {
        return prefs.getBoolean(KEY_DOUBLE_SPACE_PERIOD, true);
    }

    public void setDoubleSpacePeriodEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_DOUBLE_SPACE_PERIOD, enabled).commit();
    }

    public boolean isAutoSpacePunctuationEnabled() {
        return prefs.getBoolean(KEY_AUTO_SPACE_PUNCTUATION, false);
    }

    public void setAutoSpacePunctuationEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_SPACE_PUNCTUATION, enabled).commit();
    }

    public boolean isTouchAndHoldSymbolsEnabled() {
        return prefs.getBoolean(KEY_LONG_PRESS_SYMBOLS, true);
    }

    public void setTouchAndHoldSymbolsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_LONG_PRESS_SYMBOLS, enabled).commit();
    }

    public boolean isAutoSwitchAfterApostropheEnabled() {
        return prefs.getBoolean(KEY_AUTO_SWITCH_APOSTROPHE, true);
    }

    public void setAutoSwitchAfterApostropheEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_SWITCH_APOSTROPHE, enabled).commit();
    }

    public boolean isFhltrEnabled() {
        return prefs.getBoolean(KEY_FHLTR_ENABLED, true);
    }

    public void setFhltrEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_FHLTR_ENABLED, enabled).commit();
    }

    public boolean isShowLauncherIcon() {
        return prefs.getBoolean(KEY_SHOW_LAUNCHER_ICON, true);
    }

    public void setShowLauncherIcon(boolean enabled) {
        prefs.edit().putBoolean(KEY_SHOW_LAUNCHER_ICON, enabled).commit();
    }

    /**
     * Recent base emojis (canonical Emoji strings, including multi-codepoint flags/ZWJ).
     * Reads the v2 hex-sequence format, migrating legacy single-codepoint entries on first use.
     */
    public String[] getRecentEmojis() {
        String rawV2 = prefs.getString(KEY_RECENT_EMOJIS_V2, null);
        if (rawV2 != null && rawV2.length() > 0) {
            return parseRecentEmojis(rawV2);
        }
        String legacyRaw = prefs.getString(KEY_RECENT_EMOJIS, "");
        String[] migrated = migrateLegacyRecentEmojis(legacyRaw);
        if (migrated.length > 0) {
            prefs.edit().putString(KEY_RECENT_EMOJIS_V2, serializeRecentEmojis(migrated)).commit();
        }
        return migrated;
    }

    public void recordRecentEmoji(String emoji) {
        if (emoji == null || emoji.length() == 0) {
            return;
        }
        String[] updated = pushRecentEmoji(getRecentEmojis(), emoji, MAX_RECENT_EMOJIS);
        prefs.edit().putString(KEY_RECENT_EMOJIS_V2, serializeRecentEmojis(updated)).commit();
    }

    /** Parses the v2 format: emoji sequences separated by ';', codepoints within by ','. */
    public static String[] parseRecentEmojis(String raw) {
        if (raw == null || raw.length() == 0) {
            return new String[0];
        }
        String[] groups = raw.split(";");
        List<String> list = new ArrayList<String>(groups.length);
        for (int g = 0; g < groups.length; g++) {
            String group = groups[g].trim();
            if (group.length() == 0) {
                continue;
            }
            String[] tokens = group.split(",");
            StringBuilder emoji = new StringBuilder();
            boolean valid = true;
            for (int i = 0; i < tokens.length; i++) {
                String tok = tokens[i].trim();
                if (tok.length() == 0) {
                    valid = false;
                    break;
                }
                try {
                    int cp = Integer.parseInt(tok, 16);
                    if (!Character.isValidCodePoint(cp) || (cp >= 0xD800 && cp <= 0xDFFF) || cp == 0) {
                        valid = false;
                        break;
                    }
                    emoji.appendCodePoint(cp);
                } catch (NumberFormatException ignored) {
                    valid = false;
                    break;
                }
            }
            if (valid && emoji.length() > 0) {
                String value = emoji.toString();
                if (!list.contains(value)) {
                    list.add(value);
                }
            }
        }
        return list.toArray(new String[list.size()]);
    }

    public static String serializeRecentEmojis(String[] emojis) {
        if (emojis == null || emojis.length == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder(emojis.length * 8);
        for (int i = 0; i < emojis.length; i++) {
            String emoji = emojis[i];
            if (emoji == null || emoji.length() == 0) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(';');
            }
            int index = 0;
            boolean first = true;
            while (index < emoji.length()) {
                int cp = emoji.codePointAt(index);
                if (!first) {
                    sb.append(',');
                }
                first = false;
                sb.append(Integer.toHexString(cp).toUpperCase());
                index += Character.charCount(cp);
            }
        }
        return sb.toString();
    }

    public static String[] pushRecentEmoji(String[] existing, String emoji, int maxSize) {
        if (emoji == null || emoji.length() == 0 || maxSize <= 0) {
            return existing != null ? existing : new String[0];
        }
        List<String> list = new ArrayList<String>(maxSize);
        list.add(emoji);
        if (existing != null) {
            for (int i = 0; i < existing.length && list.size() < maxSize; i++) {
                String item = existing[i];
                if (item != null && item.length() > 0 && !item.equals(emoji)) {
                    list.add(item);
                }
            }
        }
        return list.toArray(new String[list.size()]);
    }

    /** Converts legacy comma-separated hex single-codepoint recents into emoji strings. */
    public static String[] migrateLegacyRecentEmojis(String legacyRaw) {
        int[] codePoints = parseLegacyRecentEmojiCodePoints(legacyRaw);
        List<String> list = new ArrayList<String>(codePoints.length);
        for (int i = 0; i < codePoints.length; i++) {
            String emoji = new String(Character.toChars(codePoints[i]));
            if (!list.contains(emoji)) {
                list.add(emoji);
            }
        }
        return list.toArray(new String[list.size()]);
    }

    private static int[] parseLegacyRecentEmojiCodePoints(String raw) {
        if (raw == null || raw.length() == 0) {
            return new int[0];
        }
        String[] tokens = raw.split(",");
        List<Integer> list = new ArrayList<Integer>(tokens.length);
        for (int i = 0; i < tokens.length; i++) {
            String tok = tokens[i].trim();
            if (tok.length() == 0) {
                continue;
            }
            try {
                int cp = Integer.parseInt(tok, 16);
                if (Character.isValidCodePoint(cp) && !list.contains(Integer.valueOf(cp))) {
                    list.add(Integer.valueOf(cp));
                }
            } catch (NumberFormatException ignored) {
                // Ignore corrupted entry
            }
        }
        int[] result = new int[list.size()];
        for (int i = 0; i < list.size(); i++) {
            result[i] = list.get(i).intValue();
        }
        return result;
    }
}
