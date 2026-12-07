package com.limelight.binding.input.evdev;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;

public class InputDeviceDescriptorsTest {
    @Test
    public void sameNameDevicesAreIdentifiedByTheirEventHubPath() {
        String first = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
        String second = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";
        InputDeviceDescriptors parser = new InputDeviceDescriptors();
        for (String line : Arrays.asList("INPUT MANAGER (dumpsys input)", "Event Hub State:",
                "  Devices:", "    1: USB Keyboard", "      Path: /dev/input/event7",
                "      Enabled: true", "      Descriptor: " + first,
                "    2: USB Keyboard", "      Path: /dev/input/event11",
                "      Descriptor: " + second, "    -1: Virtual", "      Path: <virtual>",
                "      Descriptor: " + first, "Input Reader State:", "      Path: /dev/input/event3",
                "      Descriptor: " + second)) {
            parser.read(line);
        }
        assertEquals(Arrays.asList("I 7 " + first, "I 11 " + second), parser.readout());
    }
}
