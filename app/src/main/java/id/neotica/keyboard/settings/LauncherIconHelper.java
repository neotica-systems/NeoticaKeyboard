package id.neotica.keyboard.settings;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

/**
 * Toggles visibility of Neotica Keyboard's Home screen launcher icon via the
 * {@code .LauncherSettingsAlias} activity-alias using API 1 {@link PackageManager} calls.
 */
public final class LauncherIconHelper {

    public static final String LAUNCHER_ALIAS_CLASS = "id.neotica.keyboard.LauncherSettingsAlias";

    private LauncherIconHelper() {}

    public static ComponentName getLauncherAliasComponent(Context context) {
        return new ComponentName(context.getPackageName(), LAUNCHER_ALIAS_CLASS);
    }

    /** Returns true when the Home screen launcher icon alias is enabled (default enabled). */
    public static boolean isLauncherIconVisible(Context context) {
        if (context == null) {
            return true;
        }
        try {
            PackageManager pm = context.getPackageManager();
            if (pm == null) {
                return true;
            }
            int state = pm.getComponentEnabledSetting(getLauncherAliasComponent(context));
            return state != PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
        } catch (RuntimeException ignored) {
            return true;
        }
    }

    /** Enables or disables the Home screen launcher icon without killing the running IME. */
    public static void setLauncherIconVisible(Context context, boolean visible) {
        if (context == null) {
            return;
        }
        try {
            PackageManager pm = context.getPackageManager();
            if (pm == null) {
                return;
            }
            int newState = visible
                    ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
            pm.setComponentEnabledSetting(
                    getLauncherAliasComponent(context),
                    newState,
                    PackageManager.DONT_KILL_APP);
        } catch (RuntimeException ignored) {
            // Defensively ignore PackageManager restrictions
        }
    }
}
