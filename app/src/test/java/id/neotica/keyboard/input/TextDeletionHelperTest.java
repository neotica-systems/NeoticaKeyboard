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
        when(ic.getTextBeforeCursor(64, 0)).thenReturn("x" + grinning);

        TextDeletionHelper.deleteBackward(ic);

        verify(ic).deleteSurroundingText(2, 0);
    }

    @Test
    public void deleteBackward_deletesSurrogatePairPlusVS16() {
        InputConnection ic = mock(InputConnection.class);
        String eye = new String(Character.toChars(0x1F441)) + "\uFE0F";
        when(ic.getTextBeforeCursor(64, 0)).thenReturn(eye);

        TextDeletionHelper.deleteBackward(ic);

        verify(ic).deleteSurroundingText(3, 0);
    }

    @Test
    public void deleteBackward_fallsBackToKeyEventWhenEmpty() {
        InputConnection ic = mock(InputConnection.class);
        when(ic.getTextBeforeCursor(64, 0)).thenReturn("");

        TextDeletionHelper.deleteBackward(ic);

        verify(ic, times(2)).sendKeyEvent(any(KeyEvent.class));
    }

    @Test
    public void computeWordDeleteLength_handlesWordsWhitespaceAndPunctuation() {
        assertEquals(5, TextDeletionHelper.computeWordDeleteLength("hello"));
        assertEquals(5, TextDeletionHelper.computeWordDeleteLength("hello world"));
        assertEquals(8, TextDeletionHelper.computeWordDeleteLength("hello world   "));
        assertEquals(3, TextDeletionHelper.computeWordDeleteLength("   "));
        assertEquals(5, TextDeletionHelper.computeWordDeleteLength("hi don't"));
        assertEquals(7, TextDeletionHelper.computeWordDeleteLength("foo-bar"));
        assertEquals(5, TextDeletionHelper.computeWordDeleteLength("line1\nline2"));
        assertEquals(0, TextDeletionHelper.computeWordDeleteLength(null));
        assertEquals(0, TextDeletionHelper.computeWordDeleteLength(""));
    }

    @Test
    public void computeWordDeleteLength_keepsAstralEmojiWhole() {
        String grinning = new String(Character.toChars(0x1F600));
        assertEquals(2, TextDeletionHelper.computeWordDeleteLength("hi " + grinning));
        assertEquals(3, TextDeletionHelper.computeWordDeleteLength("hi " + grinning + " "));
    }

    @Test
    public void deletePreviousWord_deletesWordViaInputConnection() {
        InputConnection ic = mock(InputConnection.class);
        when(ic.getTextBeforeCursor(128, 0)).thenReturn("hello world");

        TextDeletionHelper.deletePreviousWord(ic);

        verify(ic).deleteSurroundingText(5, 0);
    }

    @Test
    public void computeDeleteLength_skinToneSequenceDeletesBaseAndModifier() {
        String thumbsUp = new String(Character.toChars(0x1F44D));
        String medium = new String(Character.toChars(0x1F3FD));
        assertEquals(4, TextDeletionHelper.computeDeleteLength("hi " + thumbsUp + medium));
        assertEquals(4, TextDeletionHelper.computeDeleteLength(thumbsUp + medium));

        // BMP base + optional VS16 + modifier.
        String pointingUp = "\u261D";
        assertEquals(3, TextDeletionHelper.computeDeleteLength(pointingUp + medium));
        assertEquals(4, TextDeletionHelper.computeDeleteLength(pointingUp + "\uFE0F" + medium));

        // Modifier with no base still deletes the modifier pair only.
        assertEquals(2, TextDeletionHelper.computeDeleteLength(medium));
        assertEquals(2, TextDeletionHelper.computeDeleteLength("a" + medium));
    }

    @Test
    public void deleteBackward_deletesWholeSkinToneSequence() {
        InputConnection ic = mock(InputConnection.class);
        String thumbsUp = new String(Character.toChars(0x1F44D));
        String medium = new String(Character.toChars(0x1F3FD));
        when(ic.getTextBeforeCursor(64, 0)).thenReturn("hi " + thumbsUp + medium);

        TextDeletionHelper.deleteBackward(ic);

        verify(ic).deleteSurroundingText(4, 0);
    }


    @Test
    public void computeDeleteLength_deletesFlagsKeycapsZwjAndTagSequences() {
        String flagId = "\uD83C\uDDEE\uD83C\uDDE9"; // 🇮🇩
        assertEquals(4, TextDeletionHelper.computeDeleteLength(flagId));
        assertEquals(4, TextDeletionHelper.computeDeleteLength("hi " + flagId));

        String keycap1 = "1\uFE0F\u20E3"; // 1️⃣
        assertEquals(3, TextDeletionHelper.computeDeleteLength(keycap1));
        assertEquals(2, TextDeletionHelper.computeDeleteLength("1\u20E3"));

        String technologist = "\uD83D\uDC69\u200D\uD83D\uDCBB"; // 👩‍💻
        assertEquals(5, TextDeletionHelper.computeDeleteLength(technologist));
        assertEquals(5, TextDeletionHelper.computeDeleteLength("x" + technologist));

        String tonedTechnologist = "\uD83D\uDC69\uD83C\uDFFD\u200D\uD83D\uDCBB"; // 👩🏽‍💻
        assertEquals(7, TextDeletionHelper.computeDeleteLength(tonedTechnologist));

        // England subdivision flag: U+1F3F4 + tags 'gbeng' + cancel tag U+E007F.
        String england = "\uD83C\uDFF4\uDB40\uDC67\uDB40\uDC62\uDB40\uDC65\uDB40\uDC6E\uDB40\uDC67\uDB40\uDC7F";
        assertEquals(14, TextDeletionHelper.computeDeleteLength(england));
    }

    @Test
    public void deleteBackward_deletesWholeFlagSequence() {
        InputConnection ic = mock(InputConnection.class);
        String flagId = "\uD83C\uDDEE\uD83C\uDDE9";
        when(ic.getTextBeforeCursor(64, 0)).thenReturn("hi " + flagId);

        TextDeletionHelper.deleteBackward(ic);

        verify(ic).deleteSurroundingText(4, 0);
    }

    @Test
    public void deletePreviousWord_fallsBackToDeleteWhenEmpty() {
        InputConnection ic = mock(InputConnection.class);
        when(ic.getTextBeforeCursor(128, 0)).thenReturn("");

        TextDeletionHelper.deletePreviousWord(ic);

        verify(ic, times(2)).sendKeyEvent(any(KeyEvent.class));
    }
}
