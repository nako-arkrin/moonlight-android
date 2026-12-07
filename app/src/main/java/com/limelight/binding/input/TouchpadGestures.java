package com.limelight.binding.input;

public final class TouchpadGestures {
    private static final int MAX_CONTACTS = 32;
    private static final int TAP_DISTANCE = 16;
    private static final int TAP_TIME_MS = 220;

    public interface Listener {
        void move(float x, float y);
        void scroll(float x, float y);
        void tap(boolean secondary);
        void primaryButton(boolean down);
        void pinch();
    }

    private final Listener listener;
    private int fingers;
    private int mostFingers;
    private long downAt;
    private float lastX, lastY, distance;
    private boolean buttonPressed;
    private boolean sentPrimary, drag, softDrag, dragEnded, suppressPrimary, pinched;
    private int anchorId, movingId;
    private float peakSpread;
    private final int[] ids = new int[MAX_CONTACTS];
    private final int[] pinchIds = new int[MAX_CONTACTS];
    private final float[] xs = new float[MAX_CONTACTS], ys = new float[MAX_CONTACTS];
    private int contacts;
    private boolean hasPositions = true;

    public TouchpadGestures(Listener listener) {
        this.listener = listener;
    }

    // Coordinates are in thousandths of the usable pad width and height.
    // Negative IDs are frame-local ordinals, not persistent contact IDs.
    public void addContact(int id, float x, float y) {
        if (contacts < MAX_CONTACTS) {
            ids[contacts] = id;
            xs[contacts] = x;
            ys[contacts++] = y;
        }
    }

    public void finishFrame(long time, boolean primary, boolean otherButton, boolean tapEnabled) {
        float x = 0, y = 0;
        for (int i = 0; i < contacts; i++) {
            x += xs[i];
            y += ys[i];
        }
        update(contacts, contacts == 0 ? 0 : x / contacts, contacts == 0 ? 0 : y / contacts,
                time, primary, otherButton, tapEnabled);
        contacts = 0;
    }

    public void updateWithoutIndividualContacts(int count, float x, float y, long time,
                                                boolean primary, boolean otherButton, boolean tapEnabled) {
        hasPositions = false;
        update(count, x, y, time, primary, otherButton, tapEnabled);
        hasPositions = true;
    }

    private void update(int count, float x, float y, long time, boolean primary, boolean otherButton,
                        boolean tapEnabled) {
        if (fingers == 0 && count != 0) {
            downAt = time;
            mostFingers = 0;
            distance = 0;
            buttonPressed = false;
            drag = pinched = false;
            peakSpread = 0;
            anchorId = hasPositions ? ids[0] : -1;
        }
        buttonPressed |= primary || otherButton;
        mostFingers = Math.max(mostFingers, count);
        if (!primary) {
            suppressPrimary = false;
        }
        boolean tapHold = tapEnabled && !buttonPressed && fingers == 1 &&
                distance < TAP_DISTANCE && time - downAt >= TAP_TIME_MS;
        if (hasPositions && count == 2 && mostFingers == 2 && !drag && !otherButton &&
                ((primary && !suppressPrimary) || tapHold)) {
            if (ids[0] == anchorId || ids[1] == anchorId) {
                drag = true;
                softDrag = !primary;
                dragEnded = false;
                movingId = ids[ids[0] == anchorId ? 1 : 0];
                buttonPressed = true;
                lastX = xs[ids[0] == movingId ? 0 : 1];
                lastY = ys[ids[0] == movingId ? 0 : 1];
            }
        }
        if (drag) {
            int anchorIndex = contactIndex(anchorId);
            if (softDrag && hasPositions && count > 0 &&
                    (anchorIndex == -1 || (anchorId < 0 && count < fingers))) {
                setPrimary(false);
                drag = false;
                fingers = mostFingers = count;
                anchorId = ids[0];
                lastX = x;
                lastY = y;
                return;
            }
            if (count == 0 && primary) {
                suppressPrimary = true;
            }
            dragEnded |= count == 0 || (!softDrag && !primary);
            setPrimary(!dragEnded);
            if (!dragEnded && hasPositions && count == 2) {
                int movingIndex = anchorIndex == -1 ? contactIndex(movingId) : 1 - anchorIndex;
                if (movingIndex != -1) {
                    float xNow = xs[movingIndex], yNow = ys[movingIndex];
                    if (fingers == 2 && movingId == ids[movingIndex] && (xNow != lastX || yNow != lastY)) {
                        listener.move(xNow - lastX, yNow - lastY);
                    }
                    movingId = ids[movingIndex];
                    lastX = xNow;
                    lastY = yNow;
                }
            }
            fingers = count;
            if (count == 0 && !primary) {
                drag = false;
            }
            return;
        }
        setPrimary(primary && !suppressPrimary);
        if (count == 0 && fingers != 0) {
            if (tapEnabled && !buttonPressed && mostFingers <= 2 && distance < TAP_DISTANCE &&
                    time - downAt <= TAP_TIME_MS) {
                listener.tap(mostFingers == 2);
            }
        }
        else if (count != 0 && fingers == count) {
            float dx = x - lastX;
            float dy = y - lastY;
            distance += Math.abs(dx) + Math.abs(dy);
            if (count == 2 && mostFingers == 2 && !buttonPressed && distance >= TAP_DISTANCE) {
                listener.scroll(dx / 80, -dy / 80);
            }
            else if (count == 1 && mostFingers == 1 && (buttonPressed || distance >= TAP_DISTANCE)) {
                listener.move(dx, dy);
            }
        }
        if (hasPositions && count >= 3 && !buttonPressed && !pinched) {
            float sum = 0;
            for (int i = 0; i < count; i++) {
                float dx = xs[i] - x, dy = ys[i] - y;
                sum += dx * dx + dy * dy;
            }
            float spread = (float) Math.sqrt(sum / count);
            if (count != fingers || !samePinchContacts(count)) {
                peakSpread = spread;
                System.arraycopy(ids, 0, pinchIds, 0, count);
            }
            else {
                peakSpread = Math.max(peakSpread, spread);
                if (peakSpread - spread >= 45 && spread <= peakSpread * 0.7f) {
                    pinched = true;
                    listener.pinch();
                }
            }
        }
        fingers = count;
        lastX = x;
        lastY = y;
    }

    public void reset() {
        setPrimary(false);
        fingers = 0;
        contacts = 0;
        suppressPrimary = drag = false;
    }

    public boolean suppressesScroll() {
        return drag;
    }

    private void setPrimary(boolean down) {
        if (sentPrimary != down) {
            sentPrimary = down;
            listener.primaryButton(down);
        }
    }

    private int contactIndex(int id) {
        for (int i = 0; i < contacts; i++) {
            if (ids[i] == id) {
                return i;
            }
        }
        return -1;
    }

    private boolean samePinchContacts(int count) {
        for (int i = 0; i < count; i++) {
            int j = 0;
            while (j < count && pinchIds[j] != ids[i]) {
                j++;
            }
            if (j == count) {
                return false;
            }
        }
        return true;
    }
}
