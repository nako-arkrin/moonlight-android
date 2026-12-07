package com.limelight.binding.input.evdev;

import android.media.AudioManager;
import android.view.KeyEvent;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class LocalKeysTest {
    @Test
    public void muteOnlyTogglesOnceAndRequiresMarshmallow() {
        assertEquals(AudioManager.ADJUST_SAME,
                EvdevTranslator.localVolumeDirection(KeyEvent.KEYCODE_VOLUME_MUTE, false, 22));
        assertEquals(AudioManager.ADJUST_TOGGLE_MUTE,
                EvdevTranslator.localVolumeDirection(KeyEvent.KEYCODE_VOLUME_MUTE, false, 23));
        assertEquals(AudioManager.ADJUST_SAME,
                EvdevTranslator.localVolumeDirection(KeyEvent.KEYCODE_VOLUME_MUTE, true, 23));
        assertEquals(AudioManager.ADJUST_RAISE,
                EvdevTranslator.localVolumeDirection(KeyEvent.KEYCODE_VOLUME_UP, true, 21));
    }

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
