package edu.northeastern.cs3100.sceneitall.domain.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Represents a physical area (room/zone) in the home.
 * Areas can be nested (Composite pattern): "Upstairs" contains "Bedroom" and "Office".
 */
public final class Area {

    private final String id;
    private String name;
    private final String parentId;
    private final List<String> childAreaIds;
    private final List<String> deviceIds;

    public Area(String id, String name, String parentId) {
        this.id = Objects.requireNonNull(id);
        this.name = Objects.requireNonNull(name);
        this.parentId = parentId; // null for top-level areas
        this.childAreaIds = new ArrayList<>();
        this.deviceIds = new ArrayList<>();
    }

    public Area(String id, String name) {
        this(id, name, null);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = Objects.requireNonNull(name); }
    public String getParentId() { return parentId; }

    public List<String> getChildAreaIds() { return Collections.unmodifiableList(childAreaIds); }
    public void addChildAreaId(String areaId) { childAreaIds.add(Objects.requireNonNull(areaId)); }
    public void removeChildAreaId(String areaId) { childAreaIds.remove(areaId); }

    public List<String> getDeviceIds() { return Collections.unmodifiableList(deviceIds); }
    public void addDeviceId(String deviceId) { deviceIds.add(Objects.requireNonNull(deviceId)); }
    public void removeDeviceId(String deviceId) { deviceIds.remove(deviceId); }

    @Override
    public boolean equals(Object o) {
        return o instanceof Area a && id.equals(a.id);
    }

    @Override
    public int hashCode() { return id.hashCode(); }

    @Override
    public String toString() {
        return "Area[%s, %s, devices=%d, children=%d]".formatted(id, name, deviceIds.size(), childAreaIds.size());
    }
}
