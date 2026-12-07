package com.limelight.binding.input;

public final class TouchpadGestures {
    public interface Listener {
        void move(float x, float y);
        void scroll(float x, float y);
        void tap(boolean secondary);
    }

    private final Listener listener;
    private int fingers;
    private int mostFingers;
    private long downAt;
    private float lastX, lastY, distance;
    private boolean buttonPressed;

    public TouchpadGestures(Listener listener) {
        this.listener = listener;
    }

    // Coordinates are in thousandths of the usable pad width and height.
    public void update(int count, float x, float y, long time, boolean button) {
        if (fingers == 0 && count != 0) {
            downAt = time;
            mostFingers = 0;
            distance = 0;
            buttonPressed = false;
        }
        buttonPressed |= button;
        mostFingers = Math.max(mostFingers, count);
        if (count == 0 && fingers != 0) {
            if (!buttonPressed && mostFingers <= 2 && distance < 16 && time - downAt <= 220) {
                listener.tap(mostFingers == 2);
            }
        }
        else if (count != 0 && fingers == count) {
            float dx = x - lastX;
            float dy = y - lastY;
            distance += Math.abs(dx) + Math.abs(dy);
            if (count == 2 && mostFingers == 2 && distance >= 16) {
                listener.scroll(dx / 80, -dy / 80);
            }
            else if (count == 1 && mostFingers == 1 && (buttonPressed || distance >= 16)) {
                listener.move(dx, dy);
            }
        }
        fingers = count;
        lastX = x;
        lastY = y;
    }

    public void reset() {
        fingers = 0;
    }
}
