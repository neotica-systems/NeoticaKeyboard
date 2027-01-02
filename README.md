# Neotica Keyboard

Official standalone Android soft keyboard / Input Method Editor (`id.neotica.keyboard`) for the **[Neotica Retro Ecosystem](https://github.com/neotica-systems)** (`NeoticaOS`, `MiniDroid`, and `HoloMarket`).

Ships as a single ultra-lightweight universal APK (**`minSdkVersion 4`** / Android 1.6 Donut, **`targetSdkVersion 24`** / Android 7.0 Nougat) with zero external runtime dependencies — runs natively from Android 1.6 Donut and 2.2 Froyo all the way to modern Android (14/15/16+).

---

## Features

- **Core Layouts:** QWERTY (with single-tap Shift, double-tap Caps Lock, and auto-capitalization), **Gboard-style symbol placement** (digits `1`–`0` on row 1 and `@ # $ _ & - + ( )` / `* " ' : ; ! ?` on rows 2–3 as top-right hints and first long-press choices, with accented Latin variants preserved), **FH-LTR 2016 Abugida** (spec **v0.2.0**; QWERTY-mapped vector keycaps with toggleable top-left Latin sub-hints, full-size word-initial vowel glyphs for A/I/U/E/O, **no vowel stacking** — a vowel after any vowel emits its full-size initial-vowel glyph — automatic `n + g → c_ng` digraph, smart consonant/word-initial vowel context with Shift & long-press overrides, and `FH`/`EN` switcher), Symbols Page 1 (`?123`) & Page 2 (`=\<`) with modern currencies (`₹ ₿ ₽ ₺ € £ ¥ ¢`), Numpad (`TYPE_CLASS_NUMBER`), Phone (`TYPE_CLASS_PHONE`), Email/URL bottom-row tweaks (`.com`, `@`, `/`, `.`), and context-aware Enter actions (`Go`, `Search`, `Send`, `Next`, `Done`, `↵`).
- **Input Polish:** Long-press popups for Gboard symbols, accented Latin characters (`á é í ó ú ñ ç ü`, etc.), FH-LTR alternate vowels/digraphs, and punctuation/currency alternates; toggleable **Touch and hold keys for symbols**; configurable **long-press delay** (150–600 ms, default 380 ms); toggleable key preview popup; press-and-hold Backspace repeat with **UTF-16 surrogate-pair, variation-selector & emoji-sequence-aware deletion** (skin tones, flags, keycaps, ZWJ) and **swipe-left-to-delete-words** (longer swipe deletes more words); multi-touch rollover on API 5+ (safely isolated from API 4 Dalvik verifier); optional key-click audio feedback and **vibrate on keypress** using the system keyboard-tap haptic feedback (subtle Pixel/Gboard-style tick).
- **Shortcuts & Layout Options:** Optional **number row** (plus **number row for passwords** for password fields), **Gboard-style combined comma/emoji key** (tap = comma, long-press popup shows smiley = Emoji, FH/EN script switch when the standalone FH button is off, and gear = Settings; toggleable Emoji key, when off long-press `?123` for Emoji + Settings), toggleable **FH/EN switcher key** (when off, the script switcher moves into the combined emoji key's popup as `FH` / `EN`), **double-space period**, **auto-space for sentence punctuation** (`. , ? ! ; :`, skipped for decimals/thousands and password/email/URL fields), and **auto-switch back to the letter keyboard after an apostrophe (`'`)** typed on the symbols pages.
- **Categorized Emoji 18.0 Picker with Color & Skin Tones:** Uses the pinned **NeoticaEmoji v0.1.0** catalog (~1,923 entries) on sequence-capable OS (Android 7.0+ and NeoticaOS with `ro.neotica.emoji_sequences=1`), with **Flags** category, ZWJ sequences, keycaps and VS16 presentation. Older/unsupported devices automatically fall back to the legacy single-codepoint Emoji 17.0 catalog (no Flags tab) so flags/sequences never render as tofu. Dedicated `☺` / `ABC` toggle with persisted **Recents** (v2 multi-codepoint format with automatic migration from the old single-codepoint recents). Uses the device's system emoji font (full-color on modern Android and NeoticaOS's dual-mode NeoticaEmoji font — no emoji assets bundled). **Long-press a skin-tone-capable emoji** (135 bases, including VS16 bases) to pick from the default + 5 Fitzpatrick tones (Gboard-style popup); choosing one commits that variant and remembers it as the preferred tone (also selectable in Settings → Layout → **Emoji skin tone**), and Backspace deletes complete emoji sequences atomically. When the emoji key is hidden, long-press `?123` to open the emoji panel or Settings.
- **Themes:** Custom `Canvas`-drawn keyboard with **Neotica Indigo** default (matching `NeoticaUI`: `#181633` / `#1f1c42` background, `#788acc` hairline & accent, `#292653` keycaps, `#f8f9ff` labels), optional **Light**, and **Material You** dynamic colors from the system palette on supported Android 12+ devices (automatically disabled and hidden on unsupported versions, falling back to Indigo if previously selected).
- **Lightweight Settings:** Accessible from **Settings → Language & keyboard → Neotica Keyboard** (`KeyboardSettingsActivity`), with a built-in FH-LTR-capable test box and **Check for updates** via HoloMarket's External Intent API. Settings sections: Layout (number row, number row for passwords, emoji key, FH Latin hints, emoji skin tone on supported devices), Feedback (vibrate toggle, sound, key preview), Shortcuts (double-space period, auto-space punctuation, touch-and-hold symbols, long-press delay, auto-switch after apostrophes).

---

## Building Locally

Requires **JDK 8**, **Android SDK Platform 24**, and **Build-Tools 25.0.0**:

```bash
./gradlew test assembleDebug assembleRelease
```

### Regenerating Emoji & FH-LTR Catalogs

```bash
# Full Emoji 18.0 catalog (from the pinned NeoticaEmoji v0.1.0 catalog)
python3 scripts/generate-neotica-emoji-catalog.py

# Legacy single-codepoint Emoji 17.0 fallback catalog (requires fonttools)
python3 scripts/generate-emoji-catalog.py \
  --font ../NeoticaUI/fonts/OpenMoji-Black.ttf \
  --out app/src/main/java/id/neotica/keyboard/layout/LegacyEmojiCatalog.java

# FH-LTR 2016 v0.2.0 vector keycaps (from neotica-systems/fh-ltr)
python3 scripts/generate-fhltr-glyphs.py \
  --spec ../fh-ltr/fh_ltr_2016_spec.json \
  --out app/src/main/java/id/neotica/keyboard/layout/FhltrGlyphs.java

# Skin-tone-capable bases (135, from the pinned NeoticaEmoji v0.1.0 catalog)
python3 scripts/generate-emoji-skin-tones.py
```

### Testing via ADB

```bash
adb install -r app/build/outputs/apk/app-debug.apk
adb shell ime enable id.neotica.keyboard/.NeoticaImeService
adb shell ime set id.neotica.keyboard/.NeoticaImeService
```

---

## Consuming Releases in `NeoticaOS`

Each GitHub Release (`v*`) publishes:
- `NeoticaKeyboard-v<version>.apk` (JAR v1 + APK v2 signed, `dex 035`, `minSdkVersion 4`, `targetSdkVersion 24`, < 500 KB)
- `SHA256SUMS.txt`
- An automatic moderation draft submission to **HoloMarket** (`POST https://public.neotica.id/publish`, overridable via the `HOLOMARKET_PUBLISH_URL` repository variable; no secrets required).

`neotica-systems/NeoticaOS` pulls this release APK into `/system/app/NeoticaKeyboard.apk` via `scripts/fetch-prebuilt-apps.sh` and replaces AOSP `LatinIME`.
