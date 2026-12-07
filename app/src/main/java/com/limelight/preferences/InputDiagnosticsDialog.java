package com.limelight.preferences;

import android.app.AlertDialog;
import android.content.Context;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.widget.ScrollView;
import android.widget.TextView;

import com.limelight.R;
import com.limelight.binding.input.evdev.RawInputReader;

import java.util.ArrayDeque;
import java.util.List;

final class InputDiagnosticsDialog extends AlertDialog {
    private final TextView content;
    private final ArrayDeque<String> events = new ArrayDeque<>();
    private final StringBuilder devices = new StringBuilder();
    private long lastMotionAt;

    InputDiagnosticsDialog(Context context, boolean rootEnabled) {
        super(context);
        setTitle(R.string.title_input_diagnostics);
        setButton(BUTTON_POSITIVE, context.getString(android.R.string.ok), (dialog, which) -> dismiss());
        content = new TextView(context);
        content.setTextIsSelectable(true);
        int padding = (int) (16 * context.getResources().getDisplayMetrics().density);
        content.setPadding(padding, padding, padding, padding);
        ScrollView scrolling = new ScrollView(context);
        scrolling.addView(content);
        setView(scrolling);
        devices.append(context.getString(R.string.input_diagnostics_help)).append("\n\nAndroid:");
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice device = InputDevice.getDevice(id);
            if (device != null && !device.isVirtual()) {
                devices.append("\n").append(id).append(": ").append(device.getName())
                        .append(" — 0x").append(Integer.toHexString(device.getSources()));
            }
        }
        if (rootEnabled) {
            devices.append("\n\n/dev/input:");
            RawInputReader root = new RawInputReader(context, true, this::readRoot,
                    () -> appendEvent(context.getString(R.string.root_raw_input_fallback)));
            setOnDismissListener(dialog -> root.close());
        }
        refresh();
    }

    private void readRoot(List<String> lines) {
        String latest = null;
        for (String line : lines) {
            if (line.startsWith("D ")) {
                String[] values = line.split(" ", 13);
                if (values.length == 13) {
                    devices.append("\n/event").append(values[1]).append(": ").append(values[12]);
                    if (values[2].equals("1")) devices.append(" KEYBOARD");
                    if (values[3].equals("1")) devices.append(" MOUSE");
                    if (values[4].equals("1")) devices.append(" TOUCHPAD");
                    if (values[5].equals("1")) devices.append(" MT");
                    if (values[6].equals("1")) devices.append(" SLOTS");
                    if (values[7].equals("1")) devices.append(" WHEEL");
                    if (values[8].equals("1")) devices.append(" HWHEEL");
                    if (values[9].equals("1")) devices.append(" HI_RES_WHEEL");
                }
            }
            else if (line.startsWith("E ")) {
                String[] values = line.split(" ", 6);
                if (values.length == 6 && !values[3].equals("0")) {
                    latest = line;
                }
            }
        }
        if (latest != null && motionUpdateDue()) {
            appendEvent(latest);
        }
        else if (lines.stream().anyMatch(line -> line.startsWith("D "))) {
            refresh();
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            appendEvent("Android " + event.getDeviceId() + ": " + KeyEvent.keyCodeToString(event.getKeyCode()) +
                    " scan=" + event.getScanCode());
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_SCROLL || motionUpdateDue()) {
            appendEvent("Android " + event.getDeviceId() + ": " + MotionEvent.actionToString(event.getAction()) +
                    " source=0x" + Integer.toHexString(event.getSource()) + " contacts=" + event.getPointerCount() +
                    " scroll=" + event.getAxisValue(MotionEvent.AXIS_HSCROLL) + "," +
                    event.getAxisValue(MotionEvent.AXIS_VSCROLL));
        }
        return super.dispatchGenericMotionEvent(event);
    }

    private boolean motionUpdateDue() {
        long now = SystemClock.uptimeMillis();
        if (now - lastMotionAt < 120) {
            return false;
        }
        lastMotionAt = now;
        return true;
    }

    private void appendEvent(String line) {
        if (events.size() == 16) {
            events.removeLast();
        }
        events.addFirst(line);
        refresh();
    }

    private void refresh() {
        StringBuilder text = new StringBuilder();
        for (String event : events) {
            text.append(event).append("\n");
        }
        content.setText(text.append("\n").append(devices));
    }
}
