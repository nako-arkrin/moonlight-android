package com.limelight.binding.input.evdev;

import android.view.KeyEvent;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class LocalKeysTest {
    @Test
    public void androidLocalKeysAreNotMappedToHost() {
        assertEquals(KeyEvent.KEYCODE_VOLUME_MUTE, EvdevTranslator.translateLocalKeyCode(113));
        assertEquals(KeyEvent.KEYCODE_VOLUME_DOWN, EvdevTranslator.translateLocalKeyCode(114));
        assertEquals(KeyEvent.KEYCODE_VOLUME_UP, EvdevTranslator.translateLocalKeyCode(115));
        assertEquals(KeyEvent.KEYCODE_POWER, EvdevTranslator.translateLocalKeyCode(116));
        assertEquals(0, EvdevTranslator.translateEvdevKeyCode((short) 115));
        assertEquals(0, EvdevTranslator.translateEvdevKeyCode((short) 116));
        assertEquals(KeyEvent.KEYCODE_UNKNOWN, EvdevTranslator.translateLocalKeyCode(30));
    }
}
