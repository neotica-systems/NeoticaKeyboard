package id.neotica.keyboard.settings;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;

/**
 * Helper for launching HoloMarket's public External Intent API (introduced in HoloMarket 1.6.0)
 * to open My Apps -> App Detail for this package so users can check for updates.
 */
public final class HoloMarketUpdateHelper {

    public static final String HOLOMARKET_PACKAGE = "id.neotica.holomarket";
    public static final String ACTION_OPEN_MY_APPS = "id.neotica.holomarket.action.OPEN_MY_APPS";
    public static final String EXTRA_PACKAGE = "package";
    public static final String DEEP_LINK_PREFIX = "holomarket://my-apps?package=";

    private HoloMarketUpdateHelper() {}

    /** Builds the explicit action Intent targeting HoloMarket (API 4+ safe). */
    public static Intent buildActionIntent(String packageName) {
        Intent intent = new Intent(ACTION_OPEN_MY_APPS);
        if (packageName != null && packageName.length() > 0) {
            intent.putExtra(EXTRA_PACKAGE, packageName);
        }
        intent.setPackage(HOLOMARKET_PACKAGE);
        return intent;
    }

    /** Builds the deep-link URI string for a given package name. */
    public static String buildDeepLinkUriString(String packageName) {
        if (packageName == null || packageName.length() == 0) {
            return "holomarket://my-apps";
        }
        return DEEP_LINK_PREFIX + Uri.encode(packageName);
    }

    /** Builds the fallback deep-link View Intent. */
    public static Intent buildDeepLinkIntent(String packageName) {
        return new Intent(Intent.ACTION_VIEW, Uri.parse(buildDeepLinkUriString(packageName)));
    }

    /**
     * Launches HoloMarket from an Activity (omitting FLAG_ACTIVITY_NEW_TASK so Back
     * returns from App Detail -> My Apps -> caller Activity).
     *
     * @return {@code true} if HoloMarket (or a compatible handler) was launched,
     *         {@code false} if no handler is installed.
     */
    public static boolean openAppInHoloMarket(Activity activity) {
        if (activity == null) {
            return false;
        }
        String pkg = activity.getPackageName();
        try {
            activity.startActivity(buildActionIntent(pkg));
            return true;
        } catch (ActivityNotFoundException ignored) {
            // Fall through to implicit deep link
        }
        try {
            activity.startActivity(buildDeepLinkIntent(pkg));
            return true;
        } catch (ActivityNotFoundException ignored) {
            return false;
        }
    }
}
