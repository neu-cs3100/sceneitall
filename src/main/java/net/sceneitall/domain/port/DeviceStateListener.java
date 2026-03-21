package net.sceneitall.domain.port;

import net.sceneitall.domain.model.DeviceState;

/**
 * Callback interface for real-time device state change notifications.
 */
@FunctionalInterface
public interface DeviceStateListener {
    void onStateChanged(String deviceId, DeviceState newState);
}
