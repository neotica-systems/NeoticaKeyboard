package id.neotica.keyboard.compat;

import android.view.MotionEvent;

/**
 * Isolated API 5+ multi-touch MotionEvent accessors.
 *
 * <p>NEVER reference this class without gating behind {@code Build.VERSION.SDK_INT >= 5},
 * so Android 1.6 (API 4) Dalvik verifier never loads it and avoids {@link VerifyError}.
 * Uses bit-masking for action index rather than {@code getActionIndex()} (API 8) so
 * Android 2.0/2.1 (API 5-7) also works cleanly.
 */
public final class MultiTouchCompat {

    public static final int ACTION_MASK = 0x000000FF;
    public static final int ACTION_POINTER_DOWN = 5;
    public static final int ACTION_POINTER_UP = 6;
    private static final int ACTION_POINTER_INDEX_MASK = 0x0000FF00;
    private static final int ACTION_POINTER_INDEX_SHIFT = 8;

    private MultiTouchCompat() {}

    public static int getActionMasked(MotionEvent event) {
        return event.getAction() & ACTION_MASK;
    }

    public static int getActionIndex(MotionEvent event) {
        return (event.getAction() & ACTION_POINTER_INDEX_MASK) >> ACTION_POINTER_INDEX_SHIFT;
    }

    public static int getPointerCount(MotionEvent event) {
        return event.getPointerCount();
    }

    public static int getPointerId(MotionEvent event, int pointerIndex) {
        return event.getPointerId(pointerIndex);
    }

    public static int findPointerIndex(MotionEvent event, int pointerId) {
        return event.findPointerIndex(pointerId);
    }

    public static float getX(MotionEvent event, int pointerIndex) {
        return event.getX(pointerIndex);
    }

    public static float getY(MotionEvent event, int pointerIndex) {
        return event.getY(pointerIndex);
    }
}
