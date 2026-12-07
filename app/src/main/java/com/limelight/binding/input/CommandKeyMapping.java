package com.limelight.binding.input;

import android.view.InputDevice;
import android.view.KeyEvent;

public final class CommandKeyMapping {
    public static final String PREFERENCE_KEY = "command_key";

    private CommandKeyMapping() {}

    public static String identify(KeyEvent event) {
        InputDevice device = event.getDevice();
        if (device == null || device.isVirtual() || !event.isFromSource(InputDevice.SOURCE_KEYBOARD) ||
                (event.getFlags() & KeyEvent.FLAG_VIRTUAL_HARD_KEY) != 0) {
            return null;
        }

        return identify(device.getDescriptor(), event.getScanCode(), event.getKeyCode());
    }

    static String identify(String descriptor, int scanCode, int keyCode) {
        if (scanCode != 0) {
            return descriptor + ":scan:" + scanCode;
        }
        if (keyCode != KeyEvent.KEYCODE_UNKNOWN) {
            return descriptor + ":key:" + keyCode;
        }
        return null;
    }
}
