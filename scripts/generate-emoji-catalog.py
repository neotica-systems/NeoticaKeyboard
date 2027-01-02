#!/usr/bin/env python3
"""Generate LegacyEmojiCatalog.java from Unicode Emoji 17.0 emoji-test.txt intersected
with NeoticaUI's OpenMoji-Black.ttf cmap.

Rules enforced for Android 1.6 (Donut) / 2.2 (Froyo) Skia compatibility:
  - Strictly single-codepoint emojis only (no ZWJ U+200D, no regional-indicator
    flag pairs U+1F1E6..U+1F1FF, no Fitzpatrick skin-tone modifiers
    U+1F3FB..U+1F3FF, no keycap combining sequences U+20E3, no PUA codepoints).
  - Every emitted codepoint MUST exist in OpenMoji-Black.ttf's Unicode cmap
    with a non-empty glyph outline, guaranteeing zero tofu boxes on NeoticaOS.
  - Preserves official Unicode Emoji 17.0 category grouping and display order.

Requires: python3-fonttools (fontTools)
"""

import argparse
import os
import sys
import tempfile
import urllib.request
from fontTools.ttLib import TTFont

EMOJI_TEST_URL = "https://unicode.org/Public/17.0.0/emoji/emoji-test.txt"

# Map Unicode emoji-test.txt groups to EmojiCatalog categories (excluding Recents,
# which is managed dynamically in SharedPreferences at runtime).
GROUP_MAP = [
    ("Smileys & Emotion", "SMILEYS", "Smileys", 0x1F600),
    ("People & Body", "PEOPLE", "People", 0x1F44B),
    ("Animals & Nature", "ANIMALS", "Animals & Nature", 0x1F43E),
    ("Food & Drink", "FOOD", "Food & Drink", 0x1F355),
    ("Travel & Places", "TRAVEL", "Travel & Places", 0x2708),
    ("Activities", "ACTIVITIES", "Activities", 0x26BD),
    ("Objects", "OBJECTS", "Objects", 0x1F4A1),
    ("Symbols", "SYMBOLS", "Symbols", 0x2764),
]

GROUP_NAME_TO_KEY = {g[0]: g[1] for g in GROUP_MAP}

# Explicitly forbidden ranges/codepoints for single-codepoint emoji catalog
FORBIDDEN_CPS = (
    {0x200B, 0x200C, 0x200D, 0x2060, 0x20E3, 0xFE0E, 0xFE0F}
    | set(range(0x0000, 0x00A0))       # ASCII & C0/C1 controls
    | set(range(0xD800, 0xF900))       # Surrogates & BMP PUA
    | set(range(0x1F1E6, 0x1F200))     # Regional indicator flag halves
    | set(range(0x1F3FB, 0x1F400))     # Fitzpatrick skin-tone modifiers
    | set(range(0xE0000, 0xE0100))     # Tag characters
)


def fetch_emoji_test(url: str, cache_path: str) -> str:
    if os.path.isfile(cache_path) and os.path.getsize(cache_path) > 0:
        with open(cache_path, "r", encoding="utf-8") as fh:
            return fh.read()
    os.makedirs(os.path.dirname(cache_path), exist_ok=True)
    req = urllib.request.Request(url, headers={"User-Agent": "NeoticaKeyboard-EmojiGen/1.0"})
    with urllib.request.urlopen(req, timeout=60) as resp:
        text = resp.read().decode("utf-8")
    with open(cache_path, "w", encoding="utf-8") as fh:
        fh.write(text)
    return text


def load_visible_cmap(ttf_path: str) -> set:
    font = TTFont(ttf_path)
    try:
        cmap = font.getBestCmap() or {}
        glyf = font["glyf"] if "glyf" in font else None
        hmtx = font["hmtx"] if "hmtx" in font else None
        visible = set()
        for cp, gname in cmap.items():
            if cp in FORBIDDEN_CPS:
                continue
            if glyf is not None:
                glyph = glyf[gname]
                if glyph.numberOfContours == 0:
                    continue
            if hmtx is not None:
                adv, _ = hmtx[gname]
                if adv == 0:
                    continue
            visible.add(cp)
        return visible
    finally:
        font.close()


def parse_single_codepoint_emojis(emoji_test_text: str, font_cps: set) -> dict:
    categories = {key: [] for _, key, _, _ in GROUP_MAP}
    seen = set()
    current_key = None

    for raw_line in emoji_test_text.splitlines():
        line = raw_line.strip()
        if not line:
            continue
        if line.startswith("# group:"):
            group_name = line.split(":", 1)[1].strip()
            current_key = GROUP_NAME_TO_KEY.get(group_name)
            continue
        if line.startswith("#") or current_key is None:
            continue
        if ";" not in line:
            continue

        cp_part, rest = line.split(";", 1)
        status = rest.split("#", 1)[0].strip()
        if status not in ("fully-qualified", "minimally-qualified", "unqualified"):
            continue

        cps = [int(tok, 16) for tok in cp_part.strip().split()]
        # Reject ZWJ, keycap, tag, skin-tone, or multi-codepoint sequences.
        # Allow a single base codepoint optionally followed by U+FE0F (VS16).
        if len(cps) == 2 and cps[1] == 0xFE0F:
            base = cps[0]
        elif len(cps) == 1:
            base = cps[0]
        else:
            continue

        if base in FORBIDDEN_CPS or base in seen:
            continue
        if base not in font_cps:
            continue

        seen.add(base)
        categories[current_key].append(base)

    return categories


def format_int_array(cps: list, indent: str = "        ") -> str:
    lines = []
    per_line = 8
    for i in range(0, len(cps), per_line):
        chunk = cps[i : i + per_line]
        formatted = ", ".join(f"0x{cp:04X}" for cp in chunk)
        lines.append(f"{indent}{formatted},")
    return "\n".join(lines)


def generate_java(categories: dict, font_cps: set) -> str:
    # Verify tab icon codepoints exist in OpenMoji-Black.ttf too
    for _, key, label, icon_cp in GROUP_MAP:
        if icon_cp not in font_cps:
            raise RuntimeError(
                f"Category icon U+{icon_cp:04X} for {label} ({key}) is missing from font cmap"
            )
        if not categories[key]:
            raise RuntimeError(f"Category {label} ({key}) has zero emojis after intersection")

    total = sum(len(v) for v in categories.values())
    parts = [
        "package id.neotica.keyboard.layout;",
        "",
        "/**",
        " * Single-codepoint Emoji 17.0 catalog intersected with NeoticaUI OpenMoji-Black.ttf.",
        " *",
        f" * <p>Generated by scripts/generate-emoji-catalog.py ({total} single-codepoint emojis",
        " * across 8 static categories; Recents is managed dynamically at runtime).",
        " * Strictly excludes ZWJ sequences, regional-indicator flag pairs, skin-tone",
        " * modifiers, keycap sequences, and PUA glyphs so Android 1.6-2.2 Skia renders",
        " * every entry without tofu boxes.",
        " */",
        "final class LegacyEmojiCatalog {",
        "",
        "    public static final int CATEGORY_RECENTS = 0;",
        "    public static final int CATEGORY_SMILEYS = 1;",
        "    public static final int CATEGORY_PEOPLE = 2;",
        "    public static final int CATEGORY_ANIMALS = 3;",
        "    public static final int CATEGORY_FOOD = 4;",
        "    public static final int CATEGORY_TRAVEL = 5;",
        "    public static final int CATEGORY_ACTIVITIES = 6;",
        "    public static final int CATEGORY_OBJECTS = 7;",
        "    public static final int CATEGORY_SYMBOLS = 8;",
        "    public static final int CATEGORY_COUNT = 9;",
        "",
        "    public static final String[] CATEGORY_NAMES = {",
        '        "Recents",',
    ]
    for _, _, label, _ in GROUP_MAP:
        parts.append(f'        "{label}",')
    parts.extend([
        "    };",
        "",
        "    /** Single-codepoint OpenMoji tab icons matching CATEGORY_* indices. */",
        "    public static final int[] CATEGORY_ICON_CODEPOINTS = {",
        "        0x1F552, // Recents (clock)",
    ])
    for _, _, label, icon_cp in GROUP_MAP:
        parts.append(f"        0x{icon_cp:04X}, // {label}")
    parts.append("    };")
    parts.append("")

    for _, key, label, _ in GROUP_MAP:
        cps = categories[key]
        parts.append(f"    // {label} ({len(cps)} emojis)")
        parts.append(f"    public static final int[] {key} = {{")
        parts.append(format_int_array(cps))
        parts.append("    };")
        parts.append("")

    parts.extend([
        "    private static final int[][] STATIC_CATEGORIES = {",
        "        SMILEYS,",
        "        PEOPLE,",
        "        ANIMALS,",
        "        FOOD,",
        "        TRAVEL,",
        "        ACTIVITIES,",
        "        OBJECTS,",
        "        SYMBOLS,",
        "    };",
        "",
        "    private LegacyEmojiCatalog() {}",
        "",
        "    /** Returns the codepoints for a non-Recents category (index 1..8). */",
        "    public static int[] getStaticCategory(int categoryIndex) {",
        "        if (categoryIndex < 1 || categoryIndex >= CATEGORY_COUNT) {",
        "            return new int[0];",
        "        }",
        "        return STATIC_CATEGORIES[categoryIndex - 1];",
        "    }",
        "",
        "    /** Returns total count of single-codepoint emojis across all static categories. */",
        "    public static int getTotalStaticCount() {",
        "        int sum = 0;",
        "        for (int i = 0; i < STATIC_CATEGORIES.length; i++) {",
        "            sum += STATIC_CATEGORIES[i].length;",
        "        }",
        "        return sum;",
        "    }",
        "",
        "    /** Converts a single Unicode codepoint into a UTF-16 String for commitText(). */",
        "    public static String toEmojiString(int codePoint) {",
        "        return new String(Character.toChars(codePoint));",
        "    }",
        "}",
        "",
    ])
    return "\n".join(parts)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--font",
        required=True,
        help="Path to NeoticaUI/fonts/OpenMoji-Black.ttf",
    )
    parser.add_argument(
        "--emoji-test",
        default=None,
        help="Optional local path to Unicode emoji-test.txt (downloads Unicode 17.0 if omitted)",
    )
    parser.add_argument(
        "--out",
        default=os.path.join(
            os.path.dirname(os.path.abspath(__file__)),
            "..",
            "app",
            "src",
            "main",
            "java",
            "id",
            "neotica",
            "keyboard",
            "layout",
            "LegacyEmojiCatalog.java",
        ),
        help="Output path for LegacyEmojiCatalog.java",
    )
    args = parser.parse_args()

    if not os.path.isfile(args.font):
        print(f"ERROR: Font file not found: {args.font}", file=sys.stderr)
        return 1

    font_cps = load_visible_cmap(args.font)
    print(f"Loaded {len(font_cps)} visible non-control glyphs from {args.font}")

    if args.emoji_test:
        with open(args.emoji_test, "r", encoding="utf-8") as fh:
            emoji_test_text = fh.read()
    else:
        cache_path = os.path.join(tempfile.gettempdir(), "unicode-17.0-emoji-test.txt")
        emoji_test_text = fetch_emoji_test(EMOJI_TEST_URL, cache_path)

    categories = parse_single_codepoint_emojis(emoji_test_text, font_cps)
    total = 0
    for _, key, label, _ in GROUP_MAP:
        count = len(categories[key])
        total += count
        print(f"  {label:18s}: {count:4d}")
    print(f"Total single-codepoint emojis: {total}")

    java_src = generate_java(categories, font_cps)
    out_path = os.path.abspath(args.out)
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    with open(out_path, "w", encoding="utf-8") as fh:
        fh.write(java_src)
    print(f"Wrote {out_path}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
