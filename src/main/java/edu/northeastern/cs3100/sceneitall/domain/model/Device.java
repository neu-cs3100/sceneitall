package edu.northeastern.cs3100.sceneitall.domain.model;

import java.util.Objects;

/**
 * Represents a controllable IoT device in the smarthome.
 */
public final class Device {

    private final String id;
    private String name;
    private final DeviceType type;
    private String areaId;
    private boolean available;

    public Device(String id, String name, DeviceType type) {
        this.id = Objects.requireNonNull(id);
        this.name = Objects.requireNonNull(name);
        this.type = Objects.requireNonNull(type);
        this.available = true;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = Objects.requireNonNull(name); }
    public DeviceType getType() { return type; }
    public String getAreaId() { return areaId; }
    public void setAreaId(String areaId) { this.areaId = areaId; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }

    @Override
    public boolean equals(Object o) {
        return o instanceof Device d && id.equals(d.id);
    }

    @Override
    public int hashCode() { return id.hashCode(); }

    @Override
    public String toString() {
        return "Device[%s, %s, %s]".formatted(id, name, type);
    }
}
