package edu.northeastern.cs3100.sceneitall.domain.port;

import edu.northeastern.cs3100.sceneitall.domain.model.DeviceState;

/**
 * Callback interface for real-time device state change notifications.
 */
@FunctionalInterface
public interface DeviceStateListener {
    void onStateChanged(String deviceId, DeviceState newState);
}
