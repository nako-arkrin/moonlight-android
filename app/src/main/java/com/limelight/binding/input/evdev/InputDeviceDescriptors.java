package com.limelight.binding.input.evdev;

import java.util.ArrayList;
import java.util.List;

final class InputDeviceDescriptors {
    private final List<String> descriptors = new ArrayList<>();
    private boolean eventHub;
    private String eventId;

    void read(String line) {
        if (!line.isEmpty() && !Character.isWhitespace(line.charAt(0))) {
            eventHub = line.equals("Event Hub State:");
            eventId = null;
        }
        if (!eventHub) {
            return;
        }
        String field = line.trim();
        if (field.startsWith("Path: ")) {
            String path = field.substring("Path: ".length());
            eventId = path.matches("/dev/input/event[0-9]+") ?
                    path.substring("/dev/input/event".length()) : null;
        }
        else if (eventId != null && field.startsWith("Descriptor: ")) {
            String descriptor = field.substring("Descriptor: ".length());
            if (descriptor.matches("[0-9a-f]{40}")) {
                descriptors.add("I " + eventId + " " + descriptor);
            }
            eventId = null;
        }
    }

    List<String> readout() {
        return descriptors;
    }
}
