package id.neotica.keyboard.input;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BackspaceSwipeControllerTest {

    private static final float ACTIVATION = 24f;
    private static final float STEP = 36f;

    @Test
    public void ignoresTapsAndRightwardDrags() {
        BackspaceSwipeController controller = new BackspaceSwipeController(ACTIVATION, STEP);
        assertEquals(0, controller.onDrag(0f));
        assertEquals(0, controller.onDrag(20f));
        assertEquals(0, controller.onDrag(-10f));
        assertFalse(controller.isActive());
        assertEquals(0, controller.getWordsDeleted());
    }

    @Test
    public void firstThresholdDeletesOneWord() {
        BackspaceSwipeController controller = new BackspaceSwipeController(ACTIVATION, STEP);
        assertEquals(0, controller.onDrag(-23f));
        assertFalse(controller.isActive());

        assertEquals(1, controller.onDrag(-24f));
        assertTrue(controller.isActive());
        assertEquals(1, controller.getWordsDeleted());
    }

    @Test
    public void longerSwipeDeletesMoreWordsMonotonically() {
        // Thresholds: activation 24, step 36 => word 1 at 24, word 2 at 60, word 3 at 96.
        BackspaceSwipeController controller = new BackspaceSwipeController(ACTIVATION, STEP);
        assertEquals(1, controller.onDrag(-30f));
        assertEquals(0, controller.onDrag(-30f));
        assertEquals(0, controller.onDrag(-59f));
        assertEquals(1, controller.onDrag(-60f));
        assertEquals(0, controller.onDrag(-95f));
        assertEquals(1, controller.onDrag(-96f));
        assertEquals(3, controller.getWordsDeleted());

        // Dragging back right never restores or re-deletes words.
        assertEquals(0, controller.onDrag(-10f));
        assertEquals(0, controller.onDrag(40f));
        assertEquals(0, controller.onDrag(-90f));
        assertEquals(3, controller.getWordsDeleted());
        assertTrue(controller.isActive());
        // Extending further again resumes deletion at the next step (24 + 3*36 = 132).
        assertEquals(0, controller.onDrag(-131f));
        assertEquals(1, controller.onDrag(-132f));
        assertEquals(4, controller.getWordsDeleted());
    }

    @Test
    public void resetClearsState() {
        BackspaceSwipeController controller = new BackspaceSwipeController(ACTIVATION, STEP);
        assertEquals(1, controller.onDrag(-30f));
        controller.reset();
        assertFalse(controller.isActive());
        assertEquals(0, controller.getWordsDeleted());
        assertEquals(0, controller.onDrag(-23f));
        assertEquals(1, controller.onDrag(-24f));
    }
}
