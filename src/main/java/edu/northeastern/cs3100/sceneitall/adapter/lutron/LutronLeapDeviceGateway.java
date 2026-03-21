package edu.northeastern.cs3100.sceneitall.adapter.lutron;

import com.google.gson.JsonObject;
import edu.northeastern.cs3100.sceneitall.domain.model.Device;
import edu.northeastern.cs3100.sceneitall.domain.model.DeviceState;
import edu.northeastern.cs3100.sceneitall.domain.model.DeviceType;
import edu.northeastern.cs3100.sceneitall.domain.port.DeviceGatewayPort;
import edu.northeastern.cs3100.sceneitall.domain.port.DeviceStateListener;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * DeviceGatewayPort implementation for Lutron LEAP protocol over TLS.
 * Discovers devices via ReadRequest to /device and /zone endpoints,
 * and controls them via CreateRequest with GoToLevel commands.
 */
public class LutronLeapDeviceGateway implements DeviceGatewayPort {

    private final LutronLeapConnection connection;
    private final LutronLeapMessageCodec codec;
    private final LutronDeviceMapper mapper;
    private final List<DeviceStateListener> listeners = new CopyOnWriteArrayList<>();
    private final Map<String, DeviceType> deviceTypes = new ConcurrentHashMap<>();

    public LutronLeapDeviceGateway(LutronLeapConnection connection) {
        this(connection, new LutronLeapMessageCodec(), new LutronDeviceMapper());
    }

    /**
     * Constructor with injectable codec and mapper for testing.
     */
    public LutronLeapDeviceGateway(LutronLeapConnection connection,
                                    LutronLeapMessageCodec codec,
                                    LutronDeviceMapper mapper) {
        this.connection = Objects.requireNonNull(connection);
        this.codec = Objects.requireNonNull(codec);
        this.mapper = Objects.requireNonNull(mapper);
    }

    @Override
    public CompletableFuture<List<Device>> discoverDevices() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                ensureConnected();
                List<Device> allDevices = new ArrayList<>();

                // Query zones (primary discovery for controllable devices)
                String zoneRequest = codec.encodeReadRequest("/zone");
                String zoneResponse = connection.sendAndReceive(zoneRequest);
                JsonObject zoneMsg = codec.decode(zoneResponse);
                JsonObject zoneBody = codec.getBody(zoneMsg);
                if (zoneBody != null) {
                    List<Device> zoneDevices = mapper.toDevicesFromZones(zoneBody);
                    allDevices.addAll(zoneDevices);
                }

                // Also try device endpoint for additional info
                String deviceRequest = codec.encodeReadRequest("/device");
                String deviceResponse = connection.sendAndReceive(deviceRequest);
                JsonObject deviceMsg = codec.decode(deviceResponse);
                JsonObject deviceBody = codec.getBody(deviceMsg);
                if (deviceBody != null) {
                    List<Device> bridgeDevices = mapper.toDevices(deviceBody);
                    // Merge: add devices not already found via zones
                    for (Device d : bridgeDevices) {
                        if (allDevices.stream().noneMatch(existing -> existing.getId().equals(d.getId()))) {
                            allDevices.add(d);
                        }
                    }
                }

                // Cache device types for state queries
                for (Device device : allDevices) {
                    deviceTypes.put(device.getId(), device.getType());
                }

                return allDevices;
            } catch (IOException e) {
                throw new RuntimeException("Failed to discover Lutron devices", e);
            }
        });
    }

    @Override
    public CompletableFuture<DeviceState> queryState(String deviceId) {
        Objects.requireNonNull(deviceId);
        return CompletableFuture.supplyAsync(() -> {
            try {
                ensureConnected();
                int zoneNum = mapper.extractZoneNumber(deviceId);
                String request = codec.encodeReadRequest("/zone/" + zoneNum + "/status");
                String response = connection.sendAndReceive(request);

                JsonObject msg = codec.decode(response);
                JsonObject body = codec.getBody(msg);
                DeviceType type = deviceTypes.getOrDefault(deviceId, DeviceType.DIMMABLE_LIGHT);
                return mapper.toDeviceState(body, type);
            } catch (IOException e) {
                throw new RuntimeException("Failed to query state for " + deviceId, e);
            }
        });
    }

    @Override
    public CompletableFuture<Void> sendCommand(String deviceId, DeviceState targetState) {
        Objects.requireNonNull(deviceId);
        Objects.requireNonNull(targetState);
        return CompletableFuture.supplyAsync(() -> {
            try {
                ensureConnected();
                int zoneNum = mapper.extractZoneNumber(deviceId);
                int level = mapper.toLeapLevel(targetState);
                String request = codec.encodeGoToLevel(zoneNum, level);
                String response = connection.sendAndReceive(request);

                // Verify response was successful
                JsonObject msg = codec.decode(response);
                int statusCode = codec.getStatusCode(msg);
                if (statusCode != -1 && statusCode != 200 && statusCode != 204) {
                    throw new RuntimeException("LEAP command failed with status: " + statusCode);
                }

                // Notify listeners
                for (DeviceStateListener listener : listeners) {
                    listener.onStateChanged(deviceId, targetState);
                }

                return null;
            } catch (IOException e) {
                throw new RuntimeException("Failed to send command to " + deviceId, e);
            }
        });
    }

    @Override
    public void subscribe(DeviceStateListener listener) {
        listeners.add(Objects.requireNonNull(listener));
    }

    @Override
    public void unsubscribe(DeviceStateListener listener) {
        listeners.remove(listener);
    }

    private void ensureConnected() throws IOException {
        if (!connection.isConnected()) {
            connection.connect();
        }
    }
}
