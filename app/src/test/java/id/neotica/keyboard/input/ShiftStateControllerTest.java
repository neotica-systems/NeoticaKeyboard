package id.neotica.keyboard.input;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ShiftStateControllerTest {

    @Test
    public void singleTapShiftAutoUnshiftsAfterCharacter() {
        ShiftStateController ctrl = new ShiftStateController();
        assertEquals(ShiftStateController.SHIFT_OFF, ctrl.getState());

        ctrl.onShiftPressed(1000L);
        assertEquals(ShiftStateController.SHIFT_ON, ctrl.getState());
        assertTrue(ctrl.isShifted());
        assertFalse(ctrl.isCapsLock());

        ctrl.onCharacterCommitted();
        assertEquals(ShiftStateController.SHIFT_OFF, ctrl.getState());
        assertFalse(ctrl.isShifted());
    }

    @Test
    public void doubleTapEngagesCapsLockAndSurvivesCharacterCommits() {
        ShiftStateController ctrl = new ShiftStateController();
        ctrl.onShiftPressed(1000L);
        ctrl.onShiftPressed(1250L); // within 400ms
        assertEquals(ShiftStateController.SHIFT_CAPS_LOCK, ctrl.getState());
        assertTrue(ctrl.isCapsLock());

        ctrl.onCharacterCommitted();
        assertEquals(ShiftStateController.SHIFT_CAPS_LOCK, ctrl.getState());

        ctrl.onShiftPressed(2000L);
        assertEquals(ShiftStateController.SHIFT_OFF, ctrl.getState());
    }

    @Test
    public void slowSecondTapDisablesShift() {
        ShiftStateController ctrl = new ShiftStateController();
        ctrl.onShiftPressed(1000L);
        ctrl.onShiftPressed(1600L); // > 400ms
        assertEquals(ShiftStateController.SHIFT_OFF, ctrl.getState());
    }

    @Test
    public void autoCapRespectsPreferenceAndNeverDropsCapsLock() {
        ShiftStateController ctrl = new ShiftStateController();
        ctrl.updateAutoCap(1, true);
        assertEquals(ShiftStateController.SHIFT_ON, ctrl.getState());

        ctrl.updateAutoCap(0, true);
        assertEquals(ShiftStateController.SHIFT_OFF, ctrl.getState());

        ctrl.updateAutoCap(1, false);
        assertEquals(ShiftStateController.SHIFT_OFF, ctrl.getState());

        // Engage Caps Lock; auto-cap returning 0 must NOT cancel Caps Lock.
        ctrl.onShiftPressed(100L);
        ctrl.onShiftPressed(200L);
        assertEquals(ShiftStateController.SHIFT_CAPS_LOCK, ctrl.getState());
        ctrl.updateAutoCap(0, true);
        assertEquals(ShiftStateController.SHIFT_CAPS_LOCK, ctrl.getState());
    }
}
