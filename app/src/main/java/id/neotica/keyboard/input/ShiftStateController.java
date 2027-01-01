package id.neotica.keyboard.input;

/**
 * Manages Shift, Caps Lock (double-tap), and auto-capitalization state transitions.
 */
public final class ShiftStateController {

    public static final int SHIFT_OFF = 0;
    public static final int SHIFT_ON = 1;
    public static final int SHIFT_CAPS_LOCK = 2;

    public static final long DOUBLE_TAP_TIMEOUT_MS = 400L;

    private int state = SHIFT_OFF;
    private long lastShiftTapMs = 0L;
    private boolean autoShifted = false;

    public int getState() {
        return state;
    }

    public boolean isShifted() {
        return state == SHIFT_ON || state == SHIFT_CAPS_LOCK;
    }

    public boolean isCapsLock() {
        return state == SHIFT_CAPS_LOCK;
    }

    /**
     * Handles a user tap on the Shift key.
     *
     * <ul>
     *   <li>OFF -> ON</li>
     *   <li>ON (within double-tap window, non-auto-shift or second tap) -> CAPS_LOCK</li>
     *   <li>ON (after double-tap window) -> OFF</li>
     *   <li>CAPS_LOCK -> OFF</li>
     * </ul>
     */
    public int onShiftPressed(long nowMs) {
        if (state == SHIFT_OFF) {
            state = SHIFT_ON;
            autoShifted = false;
            lastShiftTapMs = nowMs;
        } else if (state == SHIFT_ON) {
            if (!autoShifted && (nowMs - lastShiftTapMs) <= DOUBLE_TAP_TIMEOUT_MS) {
                state = SHIFT_CAPS_LOCK;
            } else if (autoShifted && (nowMs - lastShiftTapMs) <= DOUBLE_TAP_TIMEOUT_MS) {
                state = SHIFT_CAPS_LOCK;
            } else if (autoShifted) {
                // First tap on auto-shifted state turns shift off cleanly.
                state = SHIFT_OFF;
                autoShifted = false;
                lastShiftTapMs = 0L;
            } else {
                state = SHIFT_OFF;
                lastShiftTapMs = 0L;
            }
        } else {
            state = SHIFT_OFF;
            autoShifted = false;
            lastShiftTapMs = 0L;
        }
        return state;
    }

    /**
     * Called after a letter/character is committed. Single-tap Shift drops back to OFF;
     * Caps Lock remains engaged.
     */
    public int onCharacterCommitted() {
        if (state == SHIFT_ON) {
            state = SHIFT_OFF;
            autoShifted = false;
        }
        return state;
    }

    /**
     * Applies cursor caps mode (from {@code InputConnection.getCursorCapsMode}).
     * Never overrides an active manual Caps Lock.
     */
    public int updateAutoCap(int cursorCapsMode, boolean autoCapEnabled) {
        if (state == SHIFT_CAPS_LOCK) {
            return state;
        }
        if (!autoCapEnabled) {
            if (autoShifted) {
                state = SHIFT_OFF;
                autoShifted = false;
            }
            return state;
        }
        if (cursorCapsMode != 0) {
            state = SHIFT_ON;
            autoShifted = true;
        } else if (autoShifted) {
            state = SHIFT_OFF;
            autoShifted = false;
        }
        return state;
    }

    /** Resets shift state when binding to a brand-new input session. */
    public void reset() {
        state = SHIFT_OFF;
        autoShifted = false;
        lastShiftTapMs = 0L;
    }
}
