package edu.northeastern.cs3100.sceneitall.domain.service;

import edu.northeastern.cs3100.sceneitall.domain.model.Area;
import edu.northeastern.cs3100.sceneitall.domain.model.Device;
import edu.northeastern.cs3100.sceneitall.domain.model.DeviceState;
import edu.northeastern.cs3100.sceneitall.domain.port.AreaRepository;
import edu.northeastern.cs3100.sceneitall.domain.port.DeviceGatewayPort;
import edu.northeastern.cs3100.sceneitall.domain.port.DeviceStateListener;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Service for device discovery, control, and state management.
 */
public class DeviceService {

    private final DeviceGatewayPort gateway;
    private final AreaRepository areaRepository;

    public DeviceService(DeviceGatewayPort gateway, AreaRepository areaRepository) {
        this.gateway = gateway;
        this.areaRepository = areaRepository;
    }

    public CompletableFuture<List<Device>> discoverDevices() {
        return gateway.discoverDevices();
    }

    public CompletableFuture<DeviceState> getDeviceState(String deviceId) {
        return gateway.queryState(deviceId);
    }

    public CompletableFuture<Void> controlDevice(String deviceId, DeviceState targetState) {
        return gateway.sendCommand(deviceId, targetState);
    }

    public void assignToArea(Device device, String areaId) {
        device.setAreaId(areaId);
        areaRepository.findById(areaId).ifPresent(area -> area.addDeviceId(device.getId()));
    }

    public List<Device> getDevicesInArea(String areaId) {
        return areaRepository.findById(areaId)
                .map(area -> {
                    List<Device> allDevices = gateway.discoverDevices().join();
                    return allDevices.stream()
                            .filter(d -> area.getDeviceIds().contains(d.getId()))
                            .toList();
                })
                .orElse(List.of());
    }

    public void subscribeToStateChanges(DeviceStateListener listener) {
        gateway.subscribe(listener);
    }

    public void unsubscribeFromStateChanges(DeviceStateListener listener) {
        gateway.unsubscribe(listener);
    }
}
