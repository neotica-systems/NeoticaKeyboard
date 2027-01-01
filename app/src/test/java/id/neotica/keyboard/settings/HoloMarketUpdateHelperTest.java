package id.neotica.keyboard.settings;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Matchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class HoloMarketUpdateHelperTest {

    @Test
    public void constantsMatchHoloMarketContract() {
        assertEquals("id.neotica.holomarket", HoloMarketUpdateHelper.HOLOMARKET_PACKAGE);
        assertEquals("id.neotica.holomarket.action.OPEN_MY_APPS", HoloMarketUpdateHelper.ACTION_OPEN_MY_APPS);
        assertEquals("package", HoloMarketUpdateHelper.EXTRA_PACKAGE);
        assertEquals("holomarket://my-apps", HoloMarketUpdateHelper.buildDeepLinkUriString(null));
        assertEquals("holomarket://my-apps", HoloMarketUpdateHelper.buildDeepLinkUriString(""));
    }

    @Test
    public void openAppInHoloMarket_returnsTrueWhenActionLaunches() {
        Activity activity = mock(Activity.class);
        when(activity.getPackageName()).thenReturn("id.neotica.keyboard");

        assertTrue(HoloMarketUpdateHelper.openAppInHoloMarket(activity));
        verify(activity, times(1)).startActivity(any(Intent.class));
    }

    @Test
    public void openAppInHoloMarket_fallsBackToDeepLinkAndReturnsFalseIfMissing() {
        Activity activity = mock(Activity.class);
        when(activity.getPackageName()).thenReturn("id.neotica.keyboard");
        doThrow(new ActivityNotFoundException("missing")).when(activity).startActivity(any(Intent.class));

        assertFalse(HoloMarketUpdateHelper.openAppInHoloMarket(activity));
        // Tried action intent first, then deep-link intent
        verify(activity, times(2)).startActivity(any(Intent.class));
    }
}
