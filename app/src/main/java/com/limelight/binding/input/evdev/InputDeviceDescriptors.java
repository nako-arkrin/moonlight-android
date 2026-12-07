package com.limelight.binding.input.evdev;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class InputDeviceDescriptors {
    private static final Pattern HUB_DEVICE = Pattern.compile("(-?\\d+): .*");
    private static final Pattern LOGICAL_DEVICE = Pattern.compile("Device (-?\\d+): .*");
    private static final Pattern MEMBERS = Pattern.compile("EventHub Devices: \\[([0-9\\s-]*)\\]");
    private final Map<Integer, String> eventIds = new LinkedHashMap<>();
    private final Map<Integer, String> hubDescriptors = new LinkedHashMap<>();
    private final Map<Integer, Integer> logicalIds = new LinkedHashMap<>();
    private boolean eventHub, inputReader;
    private Integer deviceId;

    void read(String line) {
        if (!line.isEmpty() && !Character.isWhitespace(line.charAt(0))) {
            eventHub = line.equals("Event Hub State:");
            inputReader = line.startsWith("Input Reader State");
            deviceId = null;
        }
        String field = line.trim();
        if (eventHub) {
            Matcher device = HUB_DEVICE.matcher(field);
            if (device.matches()) {
                deviceId = Integer.valueOf(device.group(1));
            }
            else if (deviceId != null && field.matches("Path: /dev/input/event[0-9]+")) {
                eventIds.put(deviceId, field.substring("Path: /dev/input/event".length()));
            }
            else if (deviceId != null && field.matches("Descriptor: [0-9a-f]{40}")) {
                hubDescriptors.put(deviceId, field.substring("Descriptor: ".length()));
            }
        }
        else if (inputReader) {
            Matcher device = LOGICAL_DEVICE.matcher(field);
            if (device.matches()) {
                deviceId = Integer.valueOf(device.group(1));
            }
            else if (deviceId != null) {
                Matcher members = MEMBERS.matcher(field);
                if (members.matches()) {
                    for (String id : members.group(1).trim().split("\\s+")) {
                        if (!id.isEmpty()) {
                            logicalIds.put(Integer.valueOf(id), deviceId);
                        }
                    }
                }
            }
        }
    }

    List<String> readout(IntFunction<String> logicalDescriptor) {
        List<String> descriptors = new ArrayList<>();
        eventIds.forEach((hubId, eventId) -> {
            Integer logicalId = logicalIds.get(hubId);
            String descriptor = logicalId == null ? hubDescriptors.get(hubId) :
                    logicalDescriptor.apply(logicalId);
            if (descriptor != null) {
                descriptors.add("I " + eventId + " " + descriptor);
            }
        });
        return descriptors;
    }
}
