package edu.northeastern.cs3100.sceneitall.domain.port;

import edu.northeastern.cs3100.sceneitall.domain.model.Device;
import edu.northeastern.cs3100.sceneitall.domain.model.DeviceState;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Primary port for hardware integration. Both Home Assistant and Lutron LEAP
 * adapters implement this single interface.
 *
 * All methods return CompletableFuture to support async adapter implementations
 * (network calls, TLS connections, etc.).
 */
public interface DeviceGatewayPort {

    /** Discover all available devices on the network/bridge. */
    CompletableFuture<List<Device>> discoverDevices();

    /** Query the current state of a specific device. */
    CompletableFuture<DeviceState> queryState(String deviceId);

    /** Send a command to set a device to a target state. */
    CompletableFuture<Void> sendCommand(String deviceId, DeviceState targetState);

    /** Subscribe to real-time state change events. */
    void subscribe(DeviceStateListener listener);

    /** Unsubscribe from state change events. */
    void unsubscribe(DeviceStateListener listener);
}
