package com.limelight.binding.input;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class TouchpadGesturesTest implements TouchpadGestures.Listener {
    private float x, y;
    private int taps, rightTaps, moves;
    private final TouchpadGestures gestures = new TouchpadGestures(this);

    @Override
    public void move(float x, float y) {
        moves++;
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
        gestures.update(1, 100, 100, 0, false);
        gestures.update(2, 200, 200, 20, false);
        gestures.update(2, 280, 360, 30, false);
        gestures.update(1, 100, 150, 40, false);
        gestures.update(1, 200, 250, 50, false);
        gestures.update(0, 0, 0, 60, false);
        assertEquals(1, x, 0);
        assertEquals(-2, y, 0);
        assertEquals(0, moves + taps + rightTaps);
    }

    @Test
    public void recognizesTapsAndDoesNotDuplicateButtonClicks() {
        gestures.update(1, 100, 100, 0, false);
        gestures.update(2, 200, 200, 20, false);
        gestures.update(1, 100, 100, 30, false);
        gestures.update(0, 0, 0, 40, false);
        gestures.update(1, 100, 100, 50, false);
        gestures.update(0, 0, 0, 60, false);
        gestures.update(1, 100, 100, 70, true);
        gestures.update(0, 0, 0, 80, false);
        assertEquals(1, taps);
        assertEquals(1, rightTaps);
    }
}
