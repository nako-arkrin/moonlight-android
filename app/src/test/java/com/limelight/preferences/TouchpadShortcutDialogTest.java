package com.limelight.preferences;

import android.view.InputDevice;
import android.view.KeyEvent;

import com.limelight.binding.input.TouchpadShortcut;
import com.limelight.nvstream.input.KeyboardPacket;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TouchpadShortcutDialogTest {
    @Test
    public void tabWithOrWithoutShiftKeepsFocusNavigation() {
        assertTrue(TouchpadShortcutDialog.isNavigationKey(KeyEvent.KEYCODE_TAB, 0));
        assertTrue(TouchpadShortcutDialog.isNavigationKey(KeyEvent.KEYCODE_TAB, KeyboardPacket.MODIFIER_SHIFT));
    }

    @Test
    public void tabWithCtrlAltOrMetaCanBeRecorded() {
        assertFalse(TouchpadShortcutDialog.isNavigationKey(KeyEvent.KEYCODE_TAB, KeyboardPacket.MODIFIER_CTRL));
        assertFalse(TouchpadShortcutDialog.isNavigationKey(KeyEvent.KEYCODE_TAB, KeyboardPacket.MODIFIER_ALT));
        assertFalse(TouchpadShortcutDialog.isNavigationKey(KeyEvent.KEYCODE_TAB, KeyboardPacket.MODIFIER_META));
        assertFalse(TouchpadShortcutDialog.isNavigationKey(KeyEvent.KEYCODE_TAB,
                KeyboardPacket.MODIFIER_SHIFT | KeyboardPacket.MODIFIER_META));
    }

    @Test
    public void ordinaryDpadAndBackStillNavigate() {
        assertTrue(TouchpadShortcutDialog.isNavigationKey(KeyEvent.KEYCODE_DPAD_LEFT, 0));
        assertTrue(TouchpadShortcutDialog.isNavigationKey(KeyEvent.KEYCODE_DPAD_CENTER, 0));
        assertTrue(TouchpadShortcutDialog.isNavigationKey(KeyEvent.KEYCODE_BACK, 0));
    }

    @Test
    public void physicalKeyboardSourceCanRecordTheSameNumpadDigitsAsThePicker() {
        assertTrue(TouchpadShortcutDialog.isCaptureSource(InputDevice.SOURCE_KEYBOARD, false));
        for (int code = KeyEvent.KEYCODE_NUMPAD_0; code <= KeyEvent.KEYCODE_NUMPAD_9; code++) {
            TouchpadShortcut recorded = TouchpadShortcut.fromKeyState(code, 0, null);
            assertFalse(TouchpadShortcutDialog.isNavigationKey(code, recorded.modifiers));
            assertEquals(TouchpadShortcut.create(code, 0).encode(), recorded.encode());
        }
    }

    @Test
    public void virtualKeyboardAndDpadOnlySourcesDoNotRecord() {
        assertFalse(TouchpadShortcutDialog.isCaptureSource(InputDevice.SOURCE_KEYBOARD, true));
        assertFalse(TouchpadShortcutDialog.isCaptureSource(InputDevice.SOURCE_DPAD, false));
    }
}
