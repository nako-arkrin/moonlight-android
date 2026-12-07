package com.limelight.binding.input;

import android.view.KeyEvent;

import com.limelight.nvstream.input.KeyboardPacket;

public final class TouchpadShortcut {
    public static final String ACTION_PREF = "touchpad_pinch_action";
    public static final String CUSTOM_PREF = "touchpad_pinch_shortcut";
    public static final String LAUNCHPAD = "launchpad";
    public static final String CUSTOM = "custom";
    private static final byte ALL_MODIFIERS = KeyboardPacket.MODIFIER_CTRL | KeyboardPacket.MODIFIER_SHIFT |
            KeyboardPacket.MODIFIER_ALT | KeyboardPacket.MODIFIER_META;
    public static final TouchpadShortcut LAUNCHPAD_SHORTCUT =
            new TouchpadShortcut(KeyEvent.KEYCODE_F4, (byte) (KeyboardPacket.MODIFIER_CTRL | KeyboardPacket.MODIFIER_SHIFT));

    public final int keyCode;
    public final byte modifiers;

    private TouchpadShortcut(int keyCode, byte modifiers) {
        this.keyCode = keyCode;
        this.modifiers = modifiers;
    }

    public static TouchpadShortcut fromKeyState(int keyCode, int metaState, Integer heldCommandKey) {
        if (heldCommandKey != null) {
            metaState = CommandKeyMapping.filterMetaState(metaState, heldCommandKey);
        }
        int modifiers = 0;
        if ((metaState & KeyEvent.META_CTRL_ON) != 0) modifiers |= KeyboardPacket.MODIFIER_CTRL;
        if ((metaState & KeyEvent.META_SHIFT_ON) != 0) modifiers |= KeyboardPacket.MODIFIER_SHIFT;
        if ((metaState & KeyEvent.META_ALT_ON) != 0) modifiers |= KeyboardPacket.MODIFIER_ALT;
        if ((metaState & KeyEvent.META_META_ON) != 0 || heldCommandKey != null) {
            modifiers |= KeyboardPacket.MODIFIER_META;
        }
        return create(keyCode, modifiers);
    }

    public static TouchpadShortcut parse(String value) {
        if (value != null) {
            String[] parts = value.split(":", -1);
            if (parts.length == 2) {
                try {
                    return create(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
                }
                catch (NumberFormatException ignored) {
                }
            }
        }
        return null;
    }

    public static TouchpadShortcut create(int keyCode, int modifiers) {
        if (keyCode <= 0 || keyCode > Short.MAX_VALUE || (modifiers & ~ALL_MODIFIERS) != 0 ||
                KeyboardTranslator.translateQwertyKeyCode(keyCode) == 0) {
            return null;
        }
        switch (keyCode) {
            case KeyEvent.KEYCODE_CTRL_LEFT:
            case KeyEvent.KEYCODE_CTRL_RIGHT:
            case KeyEvent.KEYCODE_SHIFT_LEFT:
            case KeyEvent.KEYCODE_SHIFT_RIGHT:
            case KeyEvent.KEYCODE_ALT_LEFT:
            case KeyEvent.KEYCODE_ALT_RIGHT:
            case KeyEvent.KEYCODE_META_LEFT:
            case KeyEvent.KEYCODE_META_RIGHT:
                return null;
            default:
                return new TouchpadShortcut(keyCode, (byte) modifiers);
        }
    }

    public String encode() {
        return keyCode + ":" + modifiers;
    }

    public String label() {
        return ((modifiers & KeyboardPacket.MODIFIER_CTRL) != 0 ? "Ctrl+" : "") +
                ((modifiers & KeyboardPacket.MODIFIER_SHIFT) != 0 ? "Shift+" : "") +
                ((modifiers & KeyboardPacket.MODIFIER_ALT) != 0 ? "Alt+" : "") +
                ((modifiers & KeyboardPacket.MODIFIER_META) != 0 ? "Command+" : "") +
                keyLabel(keyCode);
    }

    public static String keyLabel(int keyCode) {
        return KeyEvent.keyCodeToString(keyCode).replaceFirst("^KEYCODE_", "");
    }
}
