package edu.northeastern.cs3100.sceneitall.domain.model;

import java.util.Objects;

/**
 * Pairs a device ID with its target state within a Scene.
 */
public record DeviceTargetState(String deviceId, DeviceState targetState) {

    public DeviceTargetState {
        Objects.requireNonNull(deviceId);
        Objects.requireNonNull(targetState);
    }
}
