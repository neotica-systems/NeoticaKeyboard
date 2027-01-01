package id.neotica.keyboard.settings;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class LauncherIconHelperTest {

    @Test
    public void isLauncherIconVisibleReflectsPackageManagerState() {
        Context ctx = mock(Context.class);
        PackageManager pm = mock(PackageManager.class);
        when(ctx.getPackageName()).thenReturn("id.neotica.keyboard");
        when(ctx.getPackageManager()).thenReturn(pm);

        when(pm.getComponentEnabledSetting(any(ComponentName.class)))
                .thenReturn(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT);
        assertTrue(LauncherIconHelper.isLauncherIconVisible(ctx));

        when(pm.getComponentEnabledSetting(any(ComponentName.class)))
                .thenReturn(PackageManager.COMPONENT_ENABLED_STATE_ENABLED);
        assertTrue(LauncherIconHelper.isLauncherIconVisible(ctx));

        when(pm.getComponentEnabledSetting(any(ComponentName.class)))
                .thenReturn(PackageManager.COMPONENT_ENABLED_STATE_DISABLED);
        assertFalse(LauncherIconHelper.isLauncherIconVisible(ctx));
    }

    @Test
    public void setLauncherIconVisibleUpdatesComponentWithoutKillingApp() {
        Context ctx = mock(Context.class);
        PackageManager pm = mock(PackageManager.class);
        when(ctx.getPackageName()).thenReturn("id.neotica.keyboard");
        when(ctx.getPackageManager()).thenReturn(pm);

        LauncherIconHelper.setLauncherIconVisible(ctx, false);
        verify(pm).setComponentEnabledSetting(
                any(ComponentName.class),
                eq(PackageManager.COMPONENT_ENABLED_STATE_DISABLED),
                eq(PackageManager.DONT_KILL_APP));

        LauncherIconHelper.setLauncherIconVisible(ctx, true);
        verify(pm).setComponentEnabledSetting(
                any(ComponentName.class),
                eq(PackageManager.COMPONENT_ENABLED_STATE_ENABLED),
                eq(PackageManager.DONT_KILL_APP));
    }
}
