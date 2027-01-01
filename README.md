# Neotica Keyboard

Official standalone Android soft keyboard / Input Method Editor (`id.neotica.keyboard`) for the **[Neotica Retro Ecosystem](https://github.com/neotica-systems)** (`NeoticaOS`, `MiniDroid`, and `HoloMarket`).

Ships as a single ultra-lightweight universal APK (**`minSdkVersion 4`** / Android 1.6 Donut, **`targetSdkVersion 24`** / Android 7.0 Nougat) with zero external runtime dependencies — runs natively from Android 1.6 Donut and 2.2 Froyo all the way to modern Android (14/15/16+).

---

## Features

- **Core Layouts:** QWERTY (with single-tap Shift, double-tap Caps Lock, and auto-capitalization), Symbols Page 1 (`?123`) & Page 2 (`=\<`) with modern currencies (`₹ ₿ ₽ ₺ € £ ¥ ¢`), Numpad (`TYPE_CLASS_NUMBER`), Phone (`TYPE_CLASS_PHONE`), Email/URL bottom-row tweaks (`.com`, `@`, `/`, `.`), and context-aware Enter actions (`Go`, `Search`, `Send`, `Next`, `Done`, `↵`).
- **Input Polish:** Long-press popups for top-row digits (`1`–`0`), accented Latin characters (`á é í ó ú ñ ç ü`, etc.), and punctuation/currency alternates; toggleable key preview popup; press-and-hold Backspace repeat with **UTF-16 surrogate-pair & variation-selector-aware deletion**; multi-touch rollover on API 5+ (safely isolated from API 4 Dalvik verifier); optional key-click audio feedback.
- **Categorized Emoji 17.0 Picker:** Dedicated `☺` / `ABC` toggle with persisted **Recents** plus **Smileys**, **People**, **Animals & Nature**, **Food & Drink**, **Travel & Places**, **Activities**, **Objects**, and **Symbols** — strictly single-codepoint emojis intersected with `NeoticaUI`'s `OpenMoji-Black.ttf` `cmap` so zero tofu boxes appear on Android 1.6/2.2.
- **Neotica Indigo Design:** Custom `Canvas`-drawn keyboard matching `NeoticaUI` (`#181633` / `#1f1c42` background, `#788acc` hairline & accent, `#292653` keycaps, `#f8f9ff` labels), plus an optional **Light** theme.
- **Lightweight Settings:** Accessible from **Settings → Language & keyboard → Neotica Keyboard** (`KeyboardSettingsActivity`).

---

## Building Locally

Requires **JDK 8**, **Android SDK Platform 24**, and **Build-Tools 25.0.0**:

```bash
./gradlew test assembleDebug assembleRelease
```

### Regenerating the Emoji Catalog

Requires `python3` with `fonttools`:

```bash
python3 scripts/generate-emoji-catalog.py \
  --font ../NeoticaUI/fonts/OpenMoji-Black.ttf \
  --out app/src/main/java/id/neotica/keyboard/layout/EmojiCatalog.java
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
