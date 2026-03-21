package edu.northeastern.cs3100.sceneitall.domain.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A named preset of device target states.
 * Example: "Movie Night" dims lights to 20%, closes shades, turns off fans.
 */
public final class Scene {

    private final String id;
    private String name;
    private final List<DeviceTargetState> deviceStates;

    public Scene(String id, String name) {
        this.id = Objects.requireNonNull(id);
        this.name = Objects.requireNonNull(name);
        this.deviceStates = new ArrayList<>();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = Objects.requireNonNull(name); }

    public List<DeviceTargetState> getDeviceStates() {
        return Collections.unmodifiableList(deviceStates);
    }

    public void addDeviceState(DeviceTargetState entry) {
        deviceStates.removeIf(e -> e.deviceId().equals(entry.deviceId()));
        deviceStates.add(Objects.requireNonNull(entry));
    }

    public void removeDeviceState(String deviceId) {
        deviceStates.removeIf(e -> e.deviceId().equals(deviceId));
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Scene s && id.equals(s.id);
    }

    @Override
    public int hashCode() { return id.hashCode(); }

    @Override
    public String toString() {
        return "Scene[%s, %s, %d devices]".formatted(id, name, deviceStates.size());
    }
}
