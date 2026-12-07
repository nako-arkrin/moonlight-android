package com.limelight.binding.input;

public final class MouseScrollAccumulator {
    private double remainder;

    public short add(float clicks) {
        double delta = remainder + clicks * 120.0;
        int whole = (int) delta;
        int clamped = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, whole));
        remainder = delta - whole;
        return (short) clamped;
    }

    public void reset() {
        remainder = 0;
    }
}
