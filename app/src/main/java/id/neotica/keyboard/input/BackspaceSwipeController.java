package id.neotica.keyboard.input;

/**
 * Pure gesture state machine for swipe-left-on-Backspace word deletion.
 *
 * <p>While the Backspace key is held, dragging the finger left past an activation threshold
 * selects word-deletion mode; every additional step deletes one more word, so a longer swipe
 * deletes more words. The controller is monotonic: dragging back to the right does not restore
 * deleted words or re-trigger deletion.
 */
public final class BackspaceSwipeController {

    public static final float ACTIVATION_DP = 24f;
    public static final float STEP_DP = 36f;

    private final float activationPx;
    private final float stepPx;
    private boolean active;
    private int wordsDeleted;

    public BackspaceSwipeController(float density) {
        this(ACTIVATION_DP * density, STEP_DP * density);
    }

    /** Visible for tests: explicit pixel thresholds. */
    public BackspaceSwipeController(float activationPx, float stepPx) {
        this.activationPx = Math.max(1f, activationPx);
        this.stepPx = Math.max(1f, stepPx);
    }

    /**
     * Reports a horizontal drag delta relative to the Backspace touch-down point
     * (negative values mean dragging left).
     *
     * @return number of additional words to delete for this movement (0 or more)
     */
    public int onDrag(float dx) {
        if (dx >= 0f) {
            return 0;
        }
        float distanceLeft = -dx;
        if (!active) {
            if (distanceLeft < activationPx) {
                return 0;
            }
            active = true;
        }
        int targetWords = 1 + (int) ((distanceLeft - activationPx) / stepPx);
        if (targetWords <= wordsDeleted) {
            return 0;
        }
        int delta = targetWords - wordsDeleted;
        wordsDeleted = targetWords;
        return delta;
    }

    public boolean isActive() {
        return active;
    }

    public int getWordsDeleted() {
        return wordsDeleted;
    }

    public void reset() {
        active = false;
        wordsDeleted = 0;
    }
}
