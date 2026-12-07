package com.limelight.binding.input;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TouchpadGesturesTest implements TouchpadGestures.Listener {
    private float x, y;
    private int taps, rightTaps, moves;
    private int presses, releases, pinches;
    private float movedX, movedY;
    private final TouchpadGestures gestures = new TouchpadGestures(this);

    @Override
    public void move(float x, float y) {
        moves++;
        movedX += x;
        movedY += y;
    }

    @Override
    public void primaryButton(boolean down) {
        if (down) {
            presses++;
        }
        else {
            releases++;
        }
    }

    @Override
    public void pinch() {
        pinches++;
    }

    private void frame(long time, boolean primary, boolean tapEnabled, int... coordinates) {
        for (int i = 0; i < coordinates.length; i += 3) {
            gestures.addContact(coordinates[i], coordinates[i + 1], coordinates[i + 2]);
        }
        gestures.finishFrame(time, primary, false, tapEnabled);
    }

    @Test
    public void physicalDragFollowsTheSecondContactAndReleasesOnClickUp() {
        frame(0, true, false, 4, 100, 100);
        frame(20, true, false, 4, 100, 100, 7, 300, 150);
        frame(30, true, false, 7, 360, 175, 4, 110, 110);
        assertEquals(60, movedX, 0);
        assertEquals(25, movedY, 0);
        assertEquals(1, presses);
        assertEquals(0, releases);
        frame(40, false, false, 7, 450, 220, 4, 110, 110);
        frame(50, false, false);
        assertEquals(1, releases);
        assertEquals(0, x, 0);
        assertEquals(0, y, 0);
        assertEquals(0, taps + rightTaps);
    }

    @Test
    public void physicalDragReleasesWhenBothFingersLiftBeforeButtonUp() {
        frame(0, true, true, 1, 100, 100);
        frame(20, true, true, 1, 100, 100, 2, 300, 150);
        assertTrue(gestures.suppressesScroll());
        frame(30, true, true);
        assertEquals(1, releases);
        frame(40, false, true);
        assertFalse(gestures.suppressesScroll());
        frame(50, true, true);
        frame(60, false, true);
        assertEquals(2, presses);
        assertEquals(2, releases);
    }

    @Test
    public void stationaryTapHoldRequiresTapToClickAndReleasesOnResetOrLift() {
        frame(0, false, true, 1, 100, 100);
        frame(230, false, true, 1, 100, 100, 2, 300, 150);
        frame(250, false, true, 1, 100, 100, 2, 350, 150);
        assertEquals(50, movedX, 0);
        assertEquals(1, presses);
        gestures.reset();
        assertEquals(1, releases);
        frame(300, false, false, 1, 100, 100);
        frame(550, false, false, 1, 100, 100, 2, 300, 150);
        frame(560, false, false, 1, 100, 100, 2, 380, 150);
        assertEquals(1, presses);
        assertEquals(0.5f, x, 0);
    }

    @Test
    public void liftingTheTapHoldFingerReleasesAndRebasesTheRemainingPointer() {
        frame(0, false, true, 1, 100, 100);
        frame(230, false, true, 1, 100, 100, 2, 300, 150);
        frame(250, false, true, 1, 100, 100, 2, 350, 150);
        frame(260, false, true, 2, 360, 150);
        assertEquals(1, presses);
        assertEquals(1, releases);
        assertEquals(50, movedX, 0);
        assertFalse(gestures.suppressesScroll());

        frame(270, false, true, 2, 367, 155);
        frame(280, false, true);
        assertEquals(57, movedX, 0);
        assertEquals(5, movedY, 0);
        assertEquals(1, releases);
        assertEquals(0, taps + rightTaps);
    }

    @Test
    public void liftingOnlyTheMovingFingerKeepsTheTapHoldUntilTheAnchorLifts() {
        frame(0, false, true, 1, 100, 100);
        frame(230, false, true, 1, 100, 100, 2, 300, 150);
        frame(240, false, true, 1, 100, 100);
        assertEquals(1, presses);
        assertEquals(0, releases);
        frame(250, false, true);
        assertEquals(1, releases);
    }

    @Test
    public void replacingTheMovingFingerKeepsDraggingWithoutAJump() {
        frame(0, false, true, 10, 100, 100);
        frame(230, false, true, 10, 100, 100, 20, 300, 150);
        frame(250, false, true, 10, 100, 100, 20, 350, 150);
        frame(260, false, true, 10, 100, 100);
        frame(270, false, true, 30, 700, 400, 10, 100, 100);
        assertEquals(50, movedX, 0);
        assertEquals(0, movedY, 0);
        assertEquals(1, presses);
        assertEquals(0, releases);

        frame(280, false, true, 30, 710, 380, 10, 100, 100);
        assertEquals(60, movedX, 0);
        assertEquals(-20, movedY, 0);

        frame(290, false, true, 10, 100, 100, 40, 500, 600);
        assertEquals(60, movedX, 0);
        assertEquals(-20, movedY, 0);
        frame(300, false, true, 10, 100, 100, 40, 510, 610);
        assertEquals(70, movedX, 0);
        assertEquals(-10, movedY, 0);
        assertEquals(0, releases);
        frame(310, false, true);
        assertEquals(1, releases);
        assertEquals(0, taps + rightTaps);
    }

    @Test
    public void untrackedContactsReleaseOnFirstLiftRatherThanReusingTheAnchorOrdinal() {
        frame(0, false, true, -1, 100, 100);
        frame(230, false, true, -1, 100, 100, -2, 300, 150);
        frame(240, false, true, -1, 320, 150);
        assertEquals(1, releases);
        assertEquals(0, moves);
        frame(250, false, true, -1, 325, 150);
        assertEquals(5, movedX, 0);
    }

    @Test
    public void pinchIgnoresTranslationAndFiresOnceUntilAllContactsLift() {
        frame(0, false, true, 1, 100, 100, 2, 300, 100, 3, 200, 300);
        frame(10, false, true, 1, 200, 200, 2, 400, 200, 3, 300, 400);
        assertEquals(0, pinches);
        frame(20, false, true, 1, 280, 280, 2, 320, 280, 3, 300, 320);
        frame(30, false, true, 1, 200, 200, 2, 400, 200, 3, 300, 400);
        frame(40, false, true, 1, 280, 280, 2, 320, 280, 3, 300, 320);
        frame(50, false, true, 1, 280, 280, 2, 320, 280);
        frame(60, false, true);
        assertEquals(1, pinches);
        assertEquals(0, moves + taps + rightTaps);
    }

    @Override
    public void scroll(float x, float y) {
        this.x += x;
        this.y += y;
    }

    @Override
    public void tap(boolean secondary) {
        if (secondary) {
            rightTaps++;
        }
        else {
            taps++;
        }
    }

    @Test
    public void scrollsBothAxesWithoutMovingPointerOrClicking() {
        frame(0, false, true, 1, 100, 100);
        frame(20, false, true, 1, 100, 100, 2, 300, 300);
        frame(30, false, true, 1, 180, 260, 2, 380, 460);
        frame(40, false, true, 1, 100, 150);
        frame(50, false, true, 1, 200, 250);
        frame(60, false, true);
        assertEquals(1, x, 0);
        assertEquals(-2, y, 0);
        assertEquals(0, moves + taps + rightTaps);
    }

    @Test
    public void recognizesTapsAndDoesNotDuplicateButtonClicks() {
        frame(0, false, true, 1, 100, 100);
        frame(20, false, true, 1, 100, 100, 2, 300, 300);
        frame(30, false, true, 1, 100, 100);
        frame(40, false, true);
        frame(50, false, true, 1, 100, 100);
        frame(60, false, true);
        frame(70, true, true, 1, 100, 100);
        frame(80, false, true);
        assertEquals(1, taps);
        assertEquals(1, rightTaps);
    }
}
