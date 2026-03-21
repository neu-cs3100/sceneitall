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
        // Remove device from its current area if it has one
        String currentAreaId = device.getAreaId();
        if (currentAreaId != null) {
            areaRepository.findById(currentAreaId).ifPresent(oldArea -> {
                oldArea.removeDeviceId(device.getId());
                areaRepository.save(oldArea);
            });
        }

        // Set the new area on the device
        device.setAreaId(areaId);

        // Add device to the new area's device list
        if (areaId != null) {
            areaRepository.findById(areaId).ifPresent(newArea -> {
                if (!newArea.getDeviceIds().contains(device.getId())) {
                    newArea.addDeviceId(device.getId());
                }
                areaRepository.save(newArea);
            });
        }
    }

    public List<Device> getDevicesInArea(String areaId) {
        return gateway.discoverDevices().join().stream()
                .filter(d -> areaId.equals(d.getAreaId()))
                .toList();
    }

    public void subscribeToStateChanges(DeviceStateListener listener) {
        gateway.subscribe(listener);
    }

    public void unsubscribeFromStateChanges(DeviceStateListener listener) {
        gateway.unsubscribe(listener);
    }
}
