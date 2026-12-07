package com.limelight.binding.input.evdev;

import android.content.Context;
import android.media.AudioManager;
import android.os.Build;
import android.view.InputDevice;
import android.view.KeyEvent;

import com.limelight.LimeLog;
import com.limelight.binding.input.TouchpadGestures;
import com.limelight.nvstream.input.MouseButtonPacket;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class RawInputSession {
    public interface Listener extends TouchpadGestures.Listener {
        void key(short keyCode, boolean down);
        void button(byte button, boolean down);
    }

    private final Listener listener;
    private final String learnedCommand;
    private final boolean tapEnabled;
    private final AudioManager audioManager;
    private final Map<Integer, Device> devices = new HashMap<>();
    private final Map<Integer, String> descriptors = new HashMap<>();
    private final Map<Short, Integer> heldKeys = new HashMap<>();
    private final Map<Byte, Integer> heldButtons = new HashMap<>();
    private final RawInputReader reader;

    public RawInputSession(Context context, String learnedCommand, boolean tapEnabled, Listener listener,
                           Runnable finished) {
        this.listener = listener;
        this.learnedCommand = learnedCommand;
        this.tapEnabled = tapEnabled;
        audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        reader = new RawInputReader(context, false, this::read, finished);
    }

    public void close() {
        reader.close();
        heldKeys.keySet().forEach(key -> listener.key(key, false));
        heldButtons.keySet().forEach(button -> listener.button(button, false));
        heldKeys.clear();
        heldButtons.clear();
        devices.clear();
    }

    private void read(List<String> lines) {
        for (String line : lines) {
            String[] v = line.split(" ", 13);
            try {
                if (v[0].equals("I") && v.length == 3) {
                    descriptors.put(Integer.parseInt(v[1]), v[2]);
                }
                else if (v[0].equals("D") && v.length == 13) {
                    int id = Integer.parseInt(v[1]);
                    devices.put(id, new Device(v, descriptors.remove(id)));
                }
                else if (v[0].equals("R") && v.length == 2) {
                    Device device = devices.remove(Integer.parseInt(v[1]));
                    if (device != null) {
                        device.releaseButtonsAndKeys();
                    }
                }
                else if (v[0].equals("E") && v.length == 6) {
                    Device device = devices.get(Integer.parseInt(v[1]));
                    if (device != null) {
                        device.event(Long.parseLong(v[2]), Integer.parseInt(v[3]),
                                Integer.parseInt(v[4]), Integer.parseInt(v[5]));
                    }
                }
            }
            catch (NumberFormatException ignored) {
            }
        }
    }

    private short resolveKey(String name, String descriptor, int code, int scan, boolean keyboard) {
        short key = EvdevTranslator.translateEvdevKeyCode((short) code);
        if (learnedCommand != null) {
            String prefix = descriptor == null ? uniqueDescriptorForName(name) : descriptor;
            if (prefix != null && (learnedCommand.equals(prefix + ":scan:" + code) ||
                    (scan != 0 && learnedCommand.equals(prefix + ":scan:" + scan)) ||
                    (key != 0 && learnedCommand.equals(prefix + ":key:" + key)))) {
                return KeyEvent.KEYCODE_META_LEFT;
            }
        }
        return keyboard ? key : 0;
    }

    private String uniqueDescriptorForName(String name) {
        if (devices.values().stream().filter(device -> device.name.equals(name)).count() != 1) {
            return null;
        }
        String descriptor = null;
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice device = InputDevice.getDevice(id);
            if (device != null && !device.isVirtual() && device.getName().equals(name)) {
                if (descriptor != null) {
                    return null;
                }
                descriptor = device.getDescriptor();
            }
        }
        return descriptor;
    }

    private static <T> boolean changeCount(Map<T, Integer> map, T item, boolean down) {
        int previous = map.getOrDefault(item, 0);
        if (down) {
            map.put(item, previous + 1);
            return previous == 0;
        }
        if (previous <= 1) {
            map.remove(item);
            return previous == 1;
        }
        map.put(item, previous - 1);
        return false;
    }

    private static byte mouseButton(int code) {
        switch (code) {
            case 272: return MouseButtonPacket.BUTTON_LEFT;
            case 273: return MouseButtonPacket.BUTTON_RIGHT;
            case 274: return MouseButtonPacket.BUTTON_MIDDLE;
            case 275:
            case 278: return MouseButtonPacket.BUTTON_X1;
            case 276:
            case 277: return MouseButtonPacket.BUTTON_X2;
            default: return 0;
        }
    }

    private void sendLocalKey(int code, boolean repeat) {
        int key = EvdevTranslator.translateLocalKeyCode(code);
        if (key == KeyEvent.KEYCODE_VOLUME_DOWN || key == KeyEvent.KEYCODE_VOLUME_UP ||
                key == KeyEvent.KEYCODE_VOLUME_MUTE) {
            int direction = EvdevTranslator.localVolumeDirection(key, repeat, Build.VERSION.SDK_INT);
            if (audioManager != null && direction != AudioManager.ADJUST_SAME) {
                try {
                    audioManager.adjustSuggestedStreamVolume(direction, AudioManager.USE_DEFAULT_STREAM_TYPE,
                            AudioManager.FLAG_SHOW_UI);
                }
                catch (IllegalArgumentException | SecurityException e) {
                    LimeLog.warning("Android rejected local volume adjustment: " + e);
                }
            }
        }
        else if (!repeat && key != KeyEvent.KEYCODE_UNKNOWN) {
            reader.sendLocalKey(key);
        }
    }

    private final class Device {
        private final String name, descriptor;
        private final boolean keyboard, touchpad, multitouch, hasSlots;
        private final float scaleX, scaleY;
        private final TouchpadGestures gestures = new TouchpadGestures(new TouchpadGestures.Listener() {
            @Override
            public void move(float x, float y) {
                listener.move(x, y);
            }

            @Override
            public void scroll(float x, float y) {
                listener.scroll(x, y);
            }

            @Override
            public void tap(boolean secondary) {
                listener.tap(secondary);
            }

            @Override
            public void primaryButton(boolean down) {
                byte button = MouseButtonPacket.BUTTON_LEFT;
                if (changeCount(heldButtons, button, down)) listener.button(button, down);
            }

            @Override
            public void pinch() {
                listener.pinch();
            }
        });
        private final Map<Integer, Short> keys = new HashMap<>();
        private final Map<Integer, Byte> buttons = new HashMap<>();
        private final boolean[] active = new boolean[32];
        private final int[] trackingIds = new int[32];
        private final int[] x = new int[32], y = new int[32];
        private int slot, scan, dx, dy, wheel, hwheel, hiWheel, hiHwheel;
        private boolean hasHiWheel, hasHiHwheel, finger, doubleTap, dropped;
        private boolean primary;
        private int absoluteX, absoluteY;

        Device(String[] v, String descriptor) {
            name = v[12];
            this.descriptor = descriptor;
            keyboard = v[2].equals("1");
            touchpad = v[4].equals("1");
            multitouch = v[5].equals("1");
            hasSlots = v[6].equals("1");
            Arrays.fill(trackingIds, -1);
            scaleX = 1000f / Math.max(1, Integer.parseInt(v[10]));
            scaleY = 1000f / Math.max(1, Integer.parseInt(v[11]));
        }

        void releaseButtonsAndKeys() {
            gestures.reset();
            primary = false;
            for (short key : keys.values()) {
                if (changeCount(heldKeys, key, false)) listener.key(key, false);
            }
            for (byte button : buttons.values()) {
                if (changeCount(heldButtons, button, false)) listener.button(button, false);
            }
            keys.clear();
            buttons.clear();
        }

        void event(long time, int type, int code, int value) {
            if (dropped && type != 0) {
                return;
            }
            switch (type) {
                case 0:
                    if (code == 0) {
                        if (!dropped) {
                            frame(time);
                        }
                        dropped = false;
                    }
                    else if (code == 2 && multitouch && !hasSlots) {
                        slot++;
                    }
                    else if (code == 3) {
                        dropped = true;
                        releaseButtonsAndKeys();
                        Arrays.fill(active, false);
                        Arrays.fill(trackingIds, -1);
                        finger = doubleTap = false;
                        dx = dy = wheel = hwheel = hiWheel = hiHwheel = scan = slot = 0;
                        hasHiWheel = hasHiHwheel = false;
                    }
                    break;
                case 1:
                    if (code == 325 || code == 330) {
                        finger = value != 0;
                    }
                    else if (code == 333) {
                        doubleTap = value != 0;
                    }
                    else if (value == 0 || value == 1) {
                        byte button = mouseButton(code);
                        if (touchpad && button == MouseButtonPacket.BUTTON_LEFT) {
                            primary = value == 1;
                        }
                        else if (button != 0) {
                            if (value == 1 ? buttons.putIfAbsent(code, button) == null : buttons.remove(code) != null) {
                                if (changeCount(heldButtons, button, value == 1)) listener.button(button, value == 1);
                            }
                        }
                        else {
                            if (value == 1) {
                                short key = resolveKey(name, descriptor, code, scan, keyboard);
                                if (key != 0) {
                                    if (keys.putIfAbsent(code, key) == null &&
                                            changeCount(heldKeys, key, true)) listener.key(key, true);
                                }
                                else {
                                    sendLocalKey(code, false);
                                }
                            }
                            else {
                                Short key = keys.remove(code);
                                if (key != null && changeCount(heldKeys, key, false)) listener.key(key, false);
                            }
                        }
                    }
                    else if (value == 2 && !keys.containsKey(code)) {
                        sendLocalKey(code, true);
                    }
                    scan = 0;
                    break;
                case 2:
                    switch (code) {
                        case 0: dx += value; break;
                        case 1: dy += value; break;
                        case 6: hwheel += value; break;
                        case 8: wheel += value; break;
                        case 11: hiWheel += value; hasHiWheel = true; break;
                        case 12: hiHwheel += value; hasHiHwheel = true; break;
                    }
                    break;
                case 3:
                    if (code == 47) slot = value;
                    else if (code == 0) absoluteX = value;
                    else if (code == 1) absoluteY = value;
                    else if (slot >= 0 && slot < active.length) {
                        if (code == 57) {
                            active[slot] = value >= 0;
                            trackingIds[slot] = value;
                        }
                        else if (code == 53) { x[slot] = value; if (!hasSlots) active[slot] = true; }
                        else if (code == 54) { y[slot] = value; if (!hasSlots) active[slot] = true; }
                    }
                    break;
                case 4:
                    if (code == 4) scan = value;
                    break;
            }
        }

        private void frame(long time) {
            int count = 0;
            boolean suppressScroll = gestures.suppressesScroll();
            boolean relative = dx != 0 || dy != 0 || wheel != 0 || hwheel != 0 || hiWheel != 0 || hiHwheel != 0;
            if (touchpad) {
                if (multitouch) {
                    for (int i = 0; i < active.length; i++) {
                        if (active[i]) {
                            count++;
                            int id = hasSlots ? i : trackingIds[i] >= 0 ? trackingIds[i] : -1 - i;
                            gestures.addContact(id, x[i] * scaleX, y[i] * scaleY);
                        }
                    }
                    gestures.finishFrame(time, primary, !buttons.isEmpty(), tapEnabled);
                }
                else {
                    int reportedCount = relative ? 0 : doubleTap ? 2 : finger ? 1 : 0;
                    gestures.updateWithoutIndividualContacts(reportedCount, absoluteX * scaleX,
                            absoluteY * scaleY, time, primary, !buttons.isEmpty(), tapEnabled && !relative);
                }
            }
            if (count == 0) {
                if (dx != 0 || dy != 0) listener.move(dx, dy);
                if (!suppressScroll && (wheel != 0 || hwheel != 0 || hiWheel != 0 || hiHwheel != 0)) {
                    listener.scroll(hasHiHwheel ? hiHwheel / 120f : hwheel, hasHiWheel ? hiWheel / 120f : wheel);
                }
            }
            if (!hasSlots) {
                slot = 0;
                Arrays.fill(active, false);
                Arrays.fill(trackingIds, -1);
            }
            dx = dy = wheel = hwheel = hiWheel = hiHwheel = scan = 0;
            hasHiWheel = hasHiHwheel = false;
        }
    }
}
