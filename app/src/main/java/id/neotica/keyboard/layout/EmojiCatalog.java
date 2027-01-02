package id.neotica.keyboard.layout;

/**
 * Emoji catalog facade selecting between:
 * <ul>
 *   <li><b>Full catalog</b> — NeoticaEmoji v0.1.0 (Emoji 18.0) canonical strings with flags,
 *       keycaps, ZWJ and VS16 sequences, used on sequence-capable OS (Android 7.0+ or
 *       NeoticaOS with the NEMO emoji engine).</li>
 *   <li><b>Legacy catalog</b> — single-codepoint Emoji 17.0 fallback for older devices that
 *       cannot shape multi-codepoint emoji sequences.</li>
 * </ul>
 */
public final class EmojiCatalog {

    public static final int CATEGORY_RECENTS = 0;
    public static final int CATEGORY_SMILEYS = 1;
    public static final int CATEGORY_PEOPLE = 2;
    public static final int CATEGORY_ANIMALS = 3;
    public static final int CATEGORY_FOOD = 4;
    public static final int CATEGORY_TRAVEL = 5;
    public static final int CATEGORY_ACTIVITIES = 6;
    public static final int CATEGORY_OBJECTS = 7;
    public static final int CATEGORY_SYMBOLS = 8;
    public static final int CATEGORY_FLAGS = 9;

    public static final int FULL_CATEGORY_COUNT = 10;
    public static final int LEGACY_CATEGORY_COUNT = 9;

    public static final String[] CATEGORY_NAMES = {
            "Recents",
            "Smileys",
            "People",
            "Animals & Nature",
            "Food & Drink",
            "Travel & Places",
            "Activities",
            "Objects",
            "Symbols",
            "Flags",
    };

    private static final String[] FULL_ICONS = {
            "\uD83D\uDD52", // Recents (clock)
            "\uD83D\uDE00", // Smileys
            "\uD83D\uDC4B", // People
            "\uD83D\uDC3E", // Animals & Nature
            "\uD83C\uDF55", // Food & Drink
            "\u2708", // Travel & Places
            "\u26BD", // Activities
            "\uD83D\uDCA1", // Objects
            "\u2764", // Symbols
            "\uD83C\uDFC1", // Flags
    };

    private static final String[] LEGACY_ICONS = buildLegacyIcons();
    private static final String[][] LEGACY_CATEGORIES = buildLegacyCategories();

    private EmojiCatalog() {}

    /** Number of picker categories for the active catalog mode (includes Recents). */
    public static int getCategoryCount(boolean fullCatalog) {
        return fullCatalog ? FULL_CATEGORY_COUNT : LEGACY_CATEGORY_COUNT;
    }

    /** Category tab icons matching category indices. */
    public static String[] getCategoryIcons(boolean fullCatalog) {
        return fullCatalog ? FULL_ICONS : LEGACY_ICONS;
    }

    /**
     * Base emoji strings for a non-Recents category (index 1..count-1).
     * Recents and out-of-range indices return an empty array.
     */
    public static String[] getCategoryEmojis(int category, boolean fullCatalog) {
        if (fullCatalog) {
            switch (category) {
                case CATEGORY_SMILEYS:
                    return NeoticaEmojiCatalog.SMILEYS;
                case CATEGORY_PEOPLE:
                    return NeoticaEmojiCatalog.PEOPLE;
                case CATEGORY_ANIMALS:
                    return NeoticaEmojiCatalog.ANIMALS;
                case CATEGORY_FOOD:
                    return NeoticaEmojiCatalog.FOOD;
                case CATEGORY_TRAVEL:
                    return NeoticaEmojiCatalog.TRAVEL;
                case CATEGORY_ACTIVITIES:
                    return NeoticaEmojiCatalog.ACTIVITIES;
                case CATEGORY_OBJECTS:
                    return NeoticaEmojiCatalog.OBJECTS;
                case CATEGORY_SYMBOLS:
                    return NeoticaEmojiCatalog.SYMBOLS;
                case CATEGORY_FLAGS:
                    return NeoticaEmojiCatalog.FLAGS;
                default:
                    return new String[0];
            }
        }
        if (category >= CATEGORY_SMILEYS && category <= CATEGORY_SYMBOLS) {
            return LEGACY_CATEGORIES[category - 1];
        }
        return new String[0];
    }

    /** Total number of static (non-Recents) emojis in the active catalog mode. */
    public static int getTotalStaticCount(boolean fullCatalog) {
        int count = getCategoryCount(fullCatalog);
        int sum = 0;
        for (int category = 1; category < count; category++) {
            sum += getCategoryEmojis(category, fullCatalog).length;
        }
        return sum;
    }

    /** Converts a single Unicode codepoint into a UTF-16 String. */
    public static String toEmojiString(int codePoint) {
        return new String(Character.toChars(codePoint));
    }

    private static String[] buildLegacyIcons() {
        int[] cps = LegacyEmojiCatalog.CATEGORY_ICON_CODEPOINTS;
        String[] out = new String[cps.length];
        for (int i = 0; i < cps.length; i++) {
            out[i] = toEmojiString(cps[i]);
        }
        return out;
    }

    private static String[][] buildLegacyCategories() {
        String[][] out = new String[LegacyEmojiCatalog.CATEGORY_COUNT - 1][];
        for (int category = 1; category < LegacyEmojiCatalog.CATEGORY_COUNT; category++) {
            int[] cps = LegacyEmojiCatalog.getStaticCategory(category);
            String[] strings = new String[cps.length];
            for (int i = 0; i < cps.length; i++) {
                strings[i] = toEmojiString(cps[i]);
            }
            out[category - 1] = strings;
        }
        return out;
    }
}
