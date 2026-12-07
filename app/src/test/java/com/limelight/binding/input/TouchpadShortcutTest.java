package com.limelight.binding.input;

import android.view.KeyEvent;

import com.limelight.nvstream.input.KeyboardPacket;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class TouchpadShortcutTest {
    @Test
    public void manualSelectionCanSaveCommandSpaceWithoutKeyEvents() {
        TouchpadShortcut selected = TouchpadShortcut.create(KeyEvent.KEYCODE_SPACE, KeyboardPacket.MODIFIER_META);
        TouchpadShortcut saved = TouchpadShortcut.parse(selected.encode());
        assertEquals(KeyEvent.KEYCODE_SPACE, saved.keyCode);
        assertEquals(KeyboardPacket.MODIFIER_META, saved.modifiers);
    }

    @Test
    public void deliveredKeyDownCapturesBothModifiers() {
        TouchpadShortcut shortcut = TouchpadShortcut.fromKeyState(KeyEvent.KEYCODE_F4,
                KeyEvent.META_CTRL_ON | KeyEvent.META_SHIFT_ON, null);
        assertEquals(TouchpadShortcut.LAUNCHPAD_SHORTCUT.encode(), shortcut.encode());
    }

    @Test
    public void learnedCommandReplacesOriginalModifierEvenForUnknownKeyCode() {
        TouchpadShortcut leftAlt = TouchpadShortcut.fromKeyState(KeyEvent.KEYCODE_SPACE,
                KeyEvent.META_ALT_ON | KeyEvent.META_ALT_LEFT_ON, KeyEvent.KEYCODE_ALT_LEFT);
        assertEquals(KeyboardPacket.MODIFIER_META, leftAlt.modifiers);
        TouchpadShortcut hammer = TouchpadShortcut.fromKeyState(KeyEvent.KEYCODE_SPACE, 0,
                KeyEvent.KEYCODE_UNKNOWN);
        assertEquals(KeyboardPacket.MODIFIER_META, hammer.modifiers);
    }

    @Test
    public void modifierOnlyAndUnmappedShortcutsAreNotAccepted() {
        assertNull(TouchpadShortcut.create(KeyEvent.KEYCODE_SHIFT_LEFT, KeyboardPacket.MODIFIER_SHIFT));
        assertNull(TouchpadShortcut.create(KeyEvent.KEYCODE_UNKNOWN, KeyboardPacket.MODIFIER_META));
    }
}
