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

    public static int filterMetaState(int metaState, int commandKeyCode) {
        switch (commandKeyCode) {
            case KeyEvent.KEYCODE_ALT_LEFT:
                return withoutModifier(metaState, KeyEvent.META_ALT_LEFT_ON, KeyEvent.META_ALT_RIGHT_ON, KeyEvent.META_ALT_ON);
            case KeyEvent.KEYCODE_ALT_RIGHT:
                return withoutModifier(metaState, KeyEvent.META_ALT_RIGHT_ON, KeyEvent.META_ALT_LEFT_ON, KeyEvent.META_ALT_ON);
            case KeyEvent.KEYCODE_CTRL_LEFT:
                return withoutModifier(metaState, KeyEvent.META_CTRL_LEFT_ON, KeyEvent.META_CTRL_RIGHT_ON, KeyEvent.META_CTRL_ON);
            case KeyEvent.KEYCODE_CTRL_RIGHT:
                return withoutModifier(metaState, KeyEvent.META_CTRL_RIGHT_ON, KeyEvent.META_CTRL_LEFT_ON, KeyEvent.META_CTRL_ON);
            case KeyEvent.KEYCODE_SHIFT_LEFT:
                return withoutModifier(metaState, KeyEvent.META_SHIFT_LEFT_ON, KeyEvent.META_SHIFT_RIGHT_ON, KeyEvent.META_SHIFT_ON);
            case KeyEvent.KEYCODE_SHIFT_RIGHT:
                return withoutModifier(metaState, KeyEvent.META_SHIFT_RIGHT_ON, KeyEvent.META_SHIFT_LEFT_ON, KeyEvent.META_SHIFT_ON);
            default:
                return metaState;
        }
    }

    private static int withoutModifier(int metaState, int learnedSide, int otherSide, int aggregate) {
        metaState &= ~learnedSide;
        return (metaState & otherSide) != 0 ? metaState | aggregate : metaState & ~aggregate;
    }
}
