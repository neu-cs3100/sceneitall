package edu.northeastern.cs3100.sceneitall.adapter.inmemory;

import edu.northeastern.cs3100.sceneitall.domain.model.*;
import edu.northeastern.cs3100.sceneitall.domain.port.DeviceGatewayPort;
import edu.northeastern.cs3100.sceneitall.domain.port.DeviceStateListener;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In-memory device gateway for demo and testing.
 * Pre-populated with a realistic home layout.
 */
public class InMemoryDeviceGateway implements DeviceGatewayPort {

    private final Map<String, Device> devices = new LinkedHashMap<>();
    private final Map<String, DeviceState> states = new LinkedHashMap<>();
    private final List<DeviceStateListener> listeners = new CopyOnWriteArrayList<>();

    public InMemoryDeviceGateway() {
        populateDefaultHome();
    }

    private void populateDefaultHome() {
        // Living Room
        addDevice("lr-light-1", "Living Room Overhead", DeviceType.DIMMABLE_LIGHT, "living-room",
                LightState.dimmable(true, 80));
        addDevice("lr-light-2", "Living Room Lamp", DeviceType.RGBW_LIGHT, "living-room",
                LightState.rgbw(true, 60, "#FFE4B5"));
        addDevice("lr-light-3", "Accent Lights", DeviceType.SWITCHED_LIGHT, "living-room",
                LightState.switched(false));
        addDevice("lr-fan-1", "Ceiling Fan", DeviceType.FAN, "living-room",
                FanState.atSpeed(2));
        addDevice("lr-shade-1", "Front Window", DeviceType.SHADE, "living-room",
                ShadeState.atPosition(75));
        addDevice("lr-shade-2", "Side Window", DeviceType.SHADE, "living-room",
                ShadeState.open());

        // Kitchen
        addDevice("kt-light-1", "Kitchen Main", DeviceType.DIMMABLE_LIGHT, "kitchen",
                LightState.dimmable(true, 100));
        addDevice("kt-light-2", "Under-Cabinet Lights", DeviceType.SWITCHED_LIGHT, "kitchen",
                LightState.switched(true));

        // Bedroom
        addDevice("br-light-1", "Bedroom Overhead", DeviceType.DIMMABLE_LIGHT, "bedroom",
                LightState.dimmable(false, 0));
        addDevice("br-light-2", "Bedside Lamp", DeviceType.RGBW_LIGHT, "bedroom",
                LightState.rgbw(false, 30, "#FF6347"));
        addDevice("br-fan-1", "Bedroom Fan", DeviceType.FAN, "bedroom",
                FanState.off());
        addDevice("br-shade-1", "Bedroom Blinds", DeviceType.SHADE, "bedroom",
                ShadeState.closed());

        // Office
        addDevice("of-light-1", "Desk Light", DeviceType.DIMMABLE_LIGHT, "office",
                LightState.dimmable(true, 90));
        addDevice("of-light-2", "Monitor Backlight", DeviceType.RGBW_LIGHT, "office",
                LightState.rgbw(true, 40, "#4169E1"));
        addDevice("of-shade-1", "Office Blinds", DeviceType.SHADE, "office",
                ShadeState.atPosition(50));

        // Porch
        addDevice("po-light-1", "Porch Light", DeviceType.SWITCHED_LIGHT, "porch",
                LightState.switched(false));
    }

    private void addDevice(String id, String name, DeviceType type, String areaId, DeviceState state) {
        var device = new Device(id, name, type);
        device.setAreaId(areaId);
        devices.put(id, device);
        states.put(id, state);
    }

    @Override
    public CompletableFuture<List<Device>> discoverDevices() {
        return CompletableFuture.completedFuture(List.copyOf(devices.values()));
    }

    @Override
    public CompletableFuture<DeviceState> queryState(String deviceId) {
        DeviceState state = states.get(deviceId);
        if (state == null) {
            return CompletableFuture.failedFuture(
                    new NoSuchElementException("Device not found: " + deviceId));
        }
        return CompletableFuture.completedFuture(state);
    }

    @Override
    public CompletableFuture<Void> sendCommand(String deviceId, DeviceState targetState) {
        if (!devices.containsKey(deviceId)) {
            return CompletableFuture.failedFuture(
                    new NoSuchElementException("Device not found: " + deviceId));
        }
        states.put(deviceId, targetState);
        notifyListeners(deviceId, targetState);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public void subscribe(DeviceStateListener listener) {
        listeners.add(listener);
    }

    @Override
    public void unsubscribe(DeviceStateListener listener) {
        listeners.remove(listener);
    }

    private void notifyListeners(String deviceId, DeviceState newState) {
        for (var listener : listeners) {
            listener.onStateChanged(deviceId, newState);
        }
    }

    /** Expose devices for testing and initial UI population. */
    public Map<String, Device> getAllDevices() {
        return Collections.unmodifiableMap(devices);
    }

    /** Expose states for testing. */
    public Map<String, DeviceState> getAllStates() {
        return Collections.unmodifiableMap(states);
    }
}
