package edu.northeastern.cs3100.sceneitall.domain.model;

/**
 * Sealed interface representing the state of a device.
 * Each device type has its own state record.
 */
public sealed interface DeviceState permits LightState, FanState, ShadeState {
}
