package com.limelight.binding.input;

import android.view.KeyEvent;

import com.limelight.binding.input.evdev.EvdevTranslator;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

public class PhysicalInputTest {
    @Test
    public void evdevKeyboardCodesTranslateToHostVirtualKeys() {
        assertEquals((short) 0x8041, KeyboardTranslator.translateQwertyKeyCode(EvdevTranslator.translateEvdevKeyCode((short) 30)));
        assertEquals((short) 0x805B, KeyboardTranslator.translateQwertyKeyCode(EvdevTranslator.translateEvdevKeyCode((short) 125)));
        assertEquals((short) 0x805C, KeyboardTranslator.translateQwertyKeyCode(EvdevTranslator.translateEvdevKeyCode((short) 126)));
        assertEquals((short) 0x8024, KeyboardTranslator.translateQwertyKeyCode(EvdevTranslator.translateEvdevKeyCode((short) 102)));
        assertEquals(0, EvdevTranslator.translateEvdevKeyCode((short) -1));
    }
    @Test
    public void commandKeyUsesDeviceAndScanCodeWhenAvailable() {
        String learned = CommandKeyMapping.identify("tnt", 150, KeyEvent.KEYCODE_UNKNOWN);
        assertEquals(learned, CommandKeyMapping.identify("tnt", 150, KeyEvent.KEYCODE_MENU));
        assertNotEquals(learned, CommandKeyMapping.identify("tnt", 151, KeyEvent.KEYCODE_UNKNOWN));
        assertNotEquals(learned, CommandKeyMapping.identify("other", 150, KeyEvent.KEYCODE_UNKNOWN));
    }

    @Test
    public void commandKeyFallsBackToAndroidKeyCode() {
        assertEquals("tnt:key:82", CommandKeyMapping.identify("tnt", 0, KeyEvent.KEYCODE_MENU));
        assertNull(CommandKeyMapping.identify("tnt", 0, KeyEvent.KEYCODE_UNKNOWN));
    }

    @Test
    public void commandRemapRemovesOnlyTheLearnedModifier() {
        assertEquals(KeyEvent.META_SHIFT_ON,
                CommandKeyMapping.filterMetaState(KeyEvent.META_ALT_ON | KeyEvent.META_ALT_LEFT_ON |
                        KeyEvent.META_SHIFT_ON, KeyEvent.KEYCODE_ALT_LEFT));
        assertEquals(KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON,
                CommandKeyMapping.filterMetaState(KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON |
                        KeyEvent.META_CTRL_RIGHT_ON, KeyEvent.KEYCODE_CTRL_RIGHT));
        assertEquals(KeyEvent.META_CAPS_LOCK_ON,
                CommandKeyMapping.filterMetaState(KeyEvent.META_SHIFT_ON | KeyEvent.META_CAPS_LOCK_ON,
                        KeyEvent.KEYCODE_SHIFT_LEFT));
        assertEquals(KeyEvent.META_ALT_ON,
                CommandKeyMapping.filterMetaState(KeyEvent.META_ALT_ON, KeyEvent.KEYCODE_MENU));
    }

    @Test
    public void keyboardUsesSeparateHostKeyCodesForLettersAndCaseModifiers() {
        assertEquals((short) 0x8041, KeyboardTranslator.translateQwertyKeyCode(KeyEvent.KEYCODE_A));
        assertEquals((short) 0x8014, KeyboardTranslator.translateQwertyKeyCode(KeyEvent.KEYCODE_CAPS_LOCK));
        assertEquals((short) 0x80A0, KeyboardTranslator.translateQwertyKeyCode(KeyEvent.KEYCODE_SHIFT_LEFT));
        assertEquals((short) 0x80A1, KeyboardTranslator.translateQwertyKeyCode(KeyEvent.KEYCODE_SHIFT_RIGHT));
        assertEquals((short) 0x805B, KeyboardTranslator.translateQwertyKeyCode(KeyEvent.KEYCODE_META_LEFT));
        assertEquals((short) 0x805C, KeyboardTranslator.translateQwertyKeyCode(KeyEvent.KEYCODE_META_RIGHT));
    }

    @Test
    public void keyboardMapsKeypadAndPrintScreen() {
        assertEquals((short) 0x800D, KeyboardTranslator.translateQwertyKeyCode(KeyEvent.KEYCODE_NUMPAD_ENTER));
        assertEquals((short) 0x806C, KeyboardTranslator.translateQwertyKeyCode(KeyEvent.KEYCODE_NUMPAD_COMMA));
        assertEquals((short) 0x802C, KeyboardTranslator.translateQwertyKeyCode(KeyEvent.KEYCODE_SYSRQ));
    }

    @Test
    public void keypadEnterUsesExtendedReturn() {
        assertEquals(KeyboardTranslator.translateQwertyKeyCode(KeyEvent.KEYCODE_ENTER),
                KeyboardTranslator.translateQwertyKeyCode(KeyEvent.KEYCODE_NUMPAD_ENTER));
        assertEquals(0x10, KeyboardTranslator.getKeyLocationModifiers(KeyEvent.KEYCODE_NUMPAD_ENTER));
        assertEquals(0, KeyboardTranslator.getKeyLocationModifiers(KeyEvent.KEYCODE_ENTER));
    }

    @Test
    public void volumeKeysAreLeftToAndroid() {
        assertEquals(0, KeyboardTranslator.translateQwertyKeyCode(KeyEvent.KEYCODE_VOLUME_MUTE));
        assertEquals(0, KeyboardTranslator.translateQwertyKeyCode(KeyEvent.KEYCODE_VOLUME_DOWN));
        assertEquals(0, KeyboardTranslator.translateQwertyKeyCode(KeyEvent.KEYCODE_VOLUME_UP));
    }

    @Test
    public void scrollRetainsSignedSubstepsAndResets() {
        MouseScrollAccumulator scroll = new MouseScrollAccumulator();
        assertEquals(120, scroll.add(1));
        assertEquals(-60, scroll.add(-0.5f));
        assertEquals(0, scroll.add(1 / 256f));
        assertEquals(0, scroll.add(1 / 256f));
        assertEquals(1, scroll.add(1 / 256f));
        scroll.reset();
        assertEquals(0, scroll.add(-1 / 256f));
        assertEquals(0, scroll.add(-1 / 256f));
        assertEquals(-1, scroll.add(-1 / 256f));
    }
}
