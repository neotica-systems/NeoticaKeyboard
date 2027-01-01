package id.neotica.keyboard.input;

import android.view.KeyEvent;
import android.view.inputmethod.InputConnection;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.mockito.Matchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class TextDeletionHelperTest {

    @Test
    public void computeDeleteLength_asciiSingleChar() {
        assertEquals(1, TextDeletionHelper.computeDeleteLength("abc"));
    }

    @Test
    public void computeDeleteLength_bmpEmojiWithoutVS() {
        assertEquals(1, TextDeletionHelper.computeDeleteLength("a\u2764"));
    }

    @Test
    public void computeDeleteLength_bmpEmojiWithVS16() {
        assertEquals(2, TextDeletionHelper.computeDeleteLength("\u2764\uFE0F"));
    }

    @Test
    public void computeDeleteLength_bmpEmojiWithVS15() {
        assertEquals(2, TextDeletionHelper.computeDeleteLength("\u263A\uFE0E"));
    }

    @Test
    public void computeDeleteLength_surrogatePairEmoji() {
        String grinning = new String(Character.toChars(0x1F600));
        assertEquals(2, grinning.length());
        assertEquals(2, TextDeletionHelper.computeDeleteLength("hi" + grinning));

        // Emoji 17.0 Distorted Face (U+1FAEA)
        String distorted = new String(Character.toChars(0x1FAEA));
        assertEquals(2, distorted.length());
        assertEquals(2, TextDeletionHelper.computeDeleteLength(distorted));
    }

    @Test
    public void computeDeleteLength_surrogatePairWithVS16() {
        String eye = new String(Character.toChars(0x1F441)) + "\uFE0F";
        assertEquals(3, eye.length());
        assertEquals(3, TextDeletionHelper.computeDeleteLength(eye));
    }

    @Test
    public void computeDeleteLength_nullEmptyAndLoneVS() {
        assertEquals(1, TextDeletionHelper.computeDeleteLength(null));
        assertEquals(1, TextDeletionHelper.computeDeleteLength(""));
        assertEquals(1, TextDeletionHelper.computeDeleteLength("\uFE0F"));
    }

    @Test
    public void deleteBackward_deletesFullSurrogatePairViaInputConnection() {
        InputConnection ic = mock(InputConnection.class);
        String grinning = new String(Character.toChars(0x1F600));
        when(ic.getTextBeforeCursor(3, 0)).thenReturn("x" + grinning);

        TextDeletionHelper.deleteBackward(ic);

        verify(ic).deleteSurroundingText(2, 0);
    }

    @Test
    public void deleteBackward_deletesSurrogatePairPlusVS16() {
        InputConnection ic = mock(InputConnection.class);
        String eye = new String(Character.toChars(0x1F441)) + "\uFE0F";
        when(ic.getTextBeforeCursor(3, 0)).thenReturn(eye);

        TextDeletionHelper.deleteBackward(ic);

        verify(ic).deleteSurroundingText(3, 0);
    }

    @Test
    public void deleteBackward_fallsBackToKeyEventWhenEmpty() {
        InputConnection ic = mock(InputConnection.class);
        when(ic.getTextBeforeCursor(3, 0)).thenReturn("");

        TextDeletionHelper.deleteBackward(ic);

        verify(ic, times(2)).sendKeyEvent(any(KeyEvent.class));
    }
}
