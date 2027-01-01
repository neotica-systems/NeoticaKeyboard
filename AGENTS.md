# AGENTS.md — Neotica Keyboard (`neotica-systems/NeoticaKeyboard`)

**Neotica Keyboard** is the official standalone Android IME (`id.neotica.keyboard`) for the **Neotica Retro Ecosystem** (`NeoticaOS`, `MiniDroid`, and `HoloMarket`).

It ships as a **single universal APK (`minSdkVersion 4` / Android 1.6 Donut, `targetSdkVersion 24` / Android 7.0 Nougat)** that runs across all NeoticaOS versions (`donut-1.6`, `froyo-2.2`, `gingerbread-2.3`, `ics-4.0`) as well as modern Android (Android 14+ requires `targetSdkVersion >= 24`), **completely replacing AOSP `LatinIME`** in NeoticaOS while also being installable/updatable as a normal APK via **HoloMarket**.

---

## Ecosystem Context

- **Repository:** `neotica-systems/NeoticaKeyboard`
- **Package ID:** `id.neotica.keyboard`
- **IME Service:** `id.neotica.keyboard/.NeoticaImeService`
- **Settings Activity:** `id.neotica.keyboard/.settings.KeyboardSettingsActivity`
- **Sibling repos:**
  - `neotica-systems/NeoticaOS` — fetches the release APK at build time (same prebuilt pipeline as `NeoticaSetup`, `HoloMarket`, and `Neoverse`), installs it to `/system/app/NeoticaKeyboard.apk`, omits `LatinIME`, and sets `id.neotica.keyboard/.NeoticaImeService` as the default enabled IME.
  - `neotica-systems/NeoticaSetup` — reference Android 1.6 (`minSdk 4`) build/Gradle/signing configuration in the same org.
  - `neotica-systems/NeoticaUI` (`v0.2.0+`) — supplies NeoticaOS's `/system/fonts/` fallback TTFs, including `OpenMoji-Black.ttf` (single-codepoint monochrome **Emoji 17.0** outlines + zero-width `U+FE0E`/`U+FE0F`/`U+200D`/tag controls) and `NotoSansFallback-Regular.ttf` (modern currencies `₹ ₿ ₽ ₺ ₸ ₾ ₩ ⃀` and extended scripts).

---

## v0.1.0 Feature Scope

1. **Core Layouts (`320×480` HVGA portrait & landscape first, scales cleanly to `480×800` and modern screens):**
   - **QWERTY** with Shift (single-character auto-unshift + double-tap Caps Lock) and auto-capitalization (`TYPE_TEXT_FLAG_CAP_SENTENCES` / `CAP_WORDS` / `CAP_CHARACTERS`).
   - **Symbols Page 1 (`?123`) & Page 2 (`=\<`)** including modern currency glyphs supported by NeoticaOS (`₹ ₿ ₽ ₺ € £ ¥ ¢`).
   - **Numpad & Phone layouts** automatically selected for `TYPE_CLASS_NUMBER` and `TYPE_CLASS_PHONE`.
   - **Email / URL bottom-row tweaks** (`.com`, `@`, `/`, `.`) based on `EditorInfo.inputType` variation.
   - **Context-aware Enter key** (`Go`, `Search`, `Send`, `Next`, `Done`, `↵`) honoring `EditorInfo.imeOptions`.
2. **Input Polish:**
   - **Long-press popups:** top-row digits (`1`–`0`), accented Latin characters (`á é í ó ú ñ ç ü`, etc.), and punctuation/currency alternates.
   - **Key preview popup** on press (toggleable in Settings).
   - **Press-and-hold Backspace repeat** with **UTF-16 surrogate-pair-aware deletion** (critical — see Android 1.6–2.2 gotchas below).
   - **Optional key-click audio feedback** (`AudioManager.playSoundEffect`, guarded defensively).
3. **Categorized Emoji 17.0 Picker:**
   - Dedicated emoji toggle key on the main keyboard (`☺` / `ABC` toggle).
   - Categories: **Recents** (persisted in `SharedPreferences`), **Smileys**, **People**, **Animals & Nature**, **Food & Drink**, **Travel & Places**, **Activities**, **Objects**, **Symbols**.
   - Generated via `scripts/generate-emoji-catalog.py` by intersecting standard Unicode Emoji categories with `NeoticaUI/fonts/OpenMoji-Black.ttf`'s `cmap` — **single-codepoint emojis only** so zero tofu boxes ever appear on Donut/Froyo.
4. **Neotica Indigo Visual Design Language (matching `NeoticaUI`):**
   - Default **Neotica Indigo** dark theme:
     - Background: `#181633` / `#1f1c42`
     - Top hairline divider: `#788acc` (1dp)
     - Character keycap: `#292653` (pressed `#464b8c`)
     - Modifier/action keycap: `#24214a`
     - Accent (active Caps Lock, Enter, active Emoji tab): `#788acc` / `#9aaeff`
     - Primary label: `#f8f9ff`, secondary/hint label: `#c8d4ff` / `#8d99d4`
   - Optional **Light** theme toggle in `KeyboardSettingsActivity`.
5. **Lightweight Settings (`KeyboardSettingsActivity`):**
   - Accessible from Android **Settings → Language & keyboard → Neotica Keyboard** (`android:settingsActivity` in `res/xml/method.xml`).
   - Toggles: Theme (`Neotica Indigo` / `Light`), Key preview popup, Auto-capitalization, Sound on keypress.

---

## Repository Layout

```text
neotica-systems/NeoticaKeyboard/
├── AGENTS.md
├── README.md
├── .github/workflows/
│   ├── ci.yml                              # Builds APK + verifies DEX 035, minSdk 4, targetSdk 24, JAR v1 signature
│   └── release.yml                         # On v* tag: signs release APK & publishes APK + SHA256SUMS.txt
├── scripts/
│   └── generate-emoji-catalog.py           # Generates single-codepoint EmojiCatalog.java from OpenMoji-Black.ttf
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/id/neotica/keyboard/
│       │   ├── NeoticaImeService.java      # InputMethodService lifecycle & InputConnection commits
│       │   ├── input/
│       │   │   ├── ShiftStateController.java # Shift / Caps Lock / auto-cap state machine
│       │   │   └── TextDeletionHelper.java # UTF-16 surrogate-pair + VS15/VS16 aware deletion
│       │   ├── view/
│       │   │   ├── KeyboardTheme.java      # Neotica Indigo dark & Light palettes
│       │   │   ├── NeoticaKeyboardView.java # Custom Canvas-drawn keyboard (no deprecated KeyboardView)
│       │   │   ├── EmojiPickerView.java    # Scrollable categorized Emoji 17.0 grid + Recents tab
│       │   │   └── KeyPopupWindow.java     # Key preview & long-press alternate character selector
│       │   ├── layout/
│       │   │   ├── KeyboardLayouts.java    # QWERTY, Symbols 1/2, Numpad, Phone, Email/URL
│       │   │   └── EmojiCatalog.java       # Single-codepoint Emoji 17.0 catalog
│       │   ├── compat/
│       │   │   └── MultiTouchCompat.java   # API 5+ multi-touch rollover isolated from API 4 classloader
│       │   └── settings/
│       │       ├── KeyboardPrefs.java      # SharedPreferences wrapper & Recents persistence
│       │       └── KeyboardSettingsActivity.java
│       └── res/
│           ├── xml/method.xml
│           ├── values/strings.xml
│           ├── values/colors.xml
│           ├── values/styles.xml
│           └── drawable/                   # Minimal API-4-safe fallback drawables/icon
```

---

## Android 1.6 (API 4) → Modern Android Engineering Constraints (CRITICAL)

1. **Zero Heavy Dependencies:**
   - Pure Java using only public `android.*` SDK classes. **No AndroidX, no AppCompat, no Kotlin stdlib, no multidex.**
   - Target APK size: **< 500 KB**; low heap footprint for **128 MB RAM** Donut devices.
2. **DEX 035, API 24 Target SDK & APK v1 Signing Verification:**
   - Uses AGP `2.3.2`, Gradle `3.5`, JDK 8, `compileSdkVersion 24`, `targetSdkVersion 24`, `minSdkVersion 4`, `buildToolsVersion '25.0.0'`.
   - Verify in CI that the built APK contains a valid **DEX `035`** header (`dex\n035\0`), declares `minSdkVersion="4"` and `targetSdkVersion="24"`, is **< 500 KB**, and includes a **JAR v1 signature** (`META-INF/*.RSA`/`*.SF` — required by Android 1.6–6.0; v2 is co-enabled for modern Android).
3. **Custom Canvas `NeoticaKeyboardView` (No `android.inputmethodservice.KeyboardView`):**
   - Do not use AOSP's deprecated `KeyboardView` or `Keyboard` XML classes. Drawing rounded keycaps, labels, sub-hints, and icons directly with `Canvas` + `Paint` guarantees crisp rendering from `320×480` HVGA to modern high-DPI screens and avoids platform divergence.
4. **Dalvik `VerifyError` Prevention (`compat/` Isolation):**
   - Android 1.6 Dalvik verifies referenced classes/methods when loading a class. Never call API 5+ APIs (e.g., `MotionEvent.getPointerCount()`, `getPointerId()`, `ACTION_POINTER_DOWN`) directly inside `NeoticaKeyboardView`.
   - Gate them behind `if (Build.VERSION.SDK_INT >= 5)` calling a separate class in `id.neotica.keyboard.compat.*` that is never loaded on API 4.
5. **UTF-16 Surrogate-Pair Commit & Backspace (CRITICAL for Emoji 17.0):**
   - Commit emojis with `new String(Character.toChars(codePoint))` via `ic.commitText(text, 1)`.
   - On Backspace, **never** blindly call `ic.deleteSurroundingText(1, 0)` — that deletes only half of a UTF-16 surrogate pair and leaves a broken high surrogate on Android 1.6–2.2!
   - Instead, inspect `CharSequence before = ic.getTextBeforeCursor(3, 0)`:
     - If `before` ends with a variation selector (`\uFE0F` / `\uFE0E`), include it in the delete count.
     - If the preceding 2 `char`s are a UTF-16 surrogate pair (`Character.isHighSurrogate` + `Character.isLowSurrogate`), delete `2` chars (or `3` with trailing VS16).
6. **Single-Codepoint Emoji Only:**
   - Android 1.6/2.2 Skia has no HarfBuzz `GSUB` shaping. **Exclude** ZWJ sequences (`U+200D`), regional-indicator flag pairs, skin-tone modifier sequences, and keycap sequences from `EmojiCatalog.java`.
   - Verify every codepoint in `EmojiCatalog.java` exists in `NeoticaUI/fonts/OpenMoji-Black.ttf` (single-codepoint coverage up through Emoji 17.0).
7. **Manifest & Resource Compatibility:**
   - Include `android:exported="true"` on `NeoticaImeService` (required on Android 12+, accepted on API 4) and `android:permission="android.permission.BIND_INPUT_METHOD"`.
   - Keep fallback resources in unqualified `res/drawable/` and `res/layout/`. Avoid API 11+ XML attributes (`start`/`end` without `left`/`right`, `elevation`, `vector` drawables, `Theme.Holo`/`Theme.Material` in base `values/`).

---

## NeoticaOS Integration Contract (Follow-up PR in `NeoticaOS`)

Once `NeoticaKeyboard v0.1.0` is tagged and its GitHub Release publishes `NeoticaKeyboard-v0.1.0.apk` + `SHA256SUMS.txt`:
1. Pin `NEOTICAKEYBOARD_VERSION`, `NEOTICAKEYBOARD_APK_URL`, `NEOTICAKEYBOARD_APK_SHA256` in `targets/donut-1.6/target.env` and `targets/froyo-2.2/target.env`.
2. Stage `NeoticaKeyboard.apk` in `scripts/fetch-prebuilt-apps.sh` (`NEOTICAKEYBOARD_APK_PATH` local override).
3. Copy `vendor/neotica/prebuilt/NeoticaKeyboard.apk:system/app/NeoticaKeyboard.apk` in `neotica_donut.mk` & `neotica_froyo.mk`, and **remove `LatinIME`** from `PRODUCT_PACKAGES`.
4. Set `enabled_input_methods` and `default_input_method` to `id.neotica.keyboard/.NeoticaImeService` in `SettingsProvider` defaults (and assert `/system/app/NeoticaKeyboard.apk` present + `LatinIME.apk` absent in `scripts/pack-firmware.sh`).

---

## Git & Release Workflow

- Always develop on feature/fix branches and open a Pull Request against `main` (never push directly to `main` after initial bootstrap, and never merge PRs autonomously).
- Wait for CI to pass before asking the user to merge.
- **Never push a `v*` release tag without explicit user approval.**
