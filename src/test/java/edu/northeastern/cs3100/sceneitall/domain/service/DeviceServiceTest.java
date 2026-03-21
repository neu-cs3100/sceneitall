package edu.northeastern.cs3100.sceneitall.domain.service;

import edu.northeastern.cs3100.sceneitall.adapter.inmemory.InMemoryAreaRepository;
import edu.northeastern.cs3100.sceneitall.adapter.inmemory.InMemoryDeviceGateway;
import edu.northeastern.cs3100.sceneitall.domain.model.*;
import edu.northeastern.cs3100.sceneitall.domain.port.AreaRepository;
import edu.northeastern.cs3100.sceneitall.domain.port.DeviceStateListener;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.*;

class DeviceServiceTest {

    private InMemoryDeviceGateway gateway;
    private AreaRepository areaRepository;
    private DeviceService deviceService;

    @BeforeEach
    void setUp() {
        gateway = new InMemoryDeviceGateway();
        areaRepository = new InMemoryAreaRepository();
        deviceService = new DeviceService(gateway, areaRepository);
    }

    @Test
    void discoverDevices_returnsAllPrePopulatedDevices() {
        List<Device> devices = deviceService.discoverDevices().join();

        assertThat(devices).hasSize(16);
        assertThat(devices).extracting(Device::getName)
                .contains("Living Room Overhead", "Ceiling Fan", "Kitchen Main",
                        "Bedroom Blinds", "Desk Light", "Porch Light");
    }

    @Test
    void discoverDevices_containsAllDeviceTypes() {
        List<Device> devices = deviceService.discoverDevices().join();

        assertThat(devices).extracting(Device::getType)
                .contains(DeviceType.SWITCHED_LIGHT, DeviceType.DIMMABLE_LIGHT,
                        DeviceType.RGBW_LIGHT, DeviceType.FAN, DeviceType.SHADE);
    }

    @Test
    void getDeviceState_returnsCorrectState() {
        DeviceState state = deviceService.getDeviceState("lr-light-1").join();

        assertThat(state).isInstanceOf(LightState.class);
        LightState lightState = (LightState) state;
        assertThat(lightState.on()).isTrue();
        assertThat(lightState.brightness()).isEqualTo(80);
    }

    @Test
    void controlDevice_updatesDeviceState() {
        LightState newState = LightState.dimmable(false, 0);
        deviceService.controlDevice("lr-light-1", newState).join();

        DeviceState retrieved = deviceService.getDeviceState("lr-light-1").join();
        assertThat(retrieved).isEqualTo(newState);
    }

    @Test
    void controlDevice_notifiesListeners() {
        AtomicReference<String> notifiedDeviceId = new AtomicReference<>();
        AtomicReference<DeviceState> notifiedState = new AtomicReference<>();

        DeviceStateListener listener = (deviceId, newState) -> {
            notifiedDeviceId.set(deviceId);
            notifiedState.set(newState);
        };

        deviceService.subscribeToStateChanges(listener);

        FanState newState = FanState.atSpeed(4);
        deviceService.controlDevice("lr-fan-1", newState).join();

        assertThat(notifiedDeviceId.get()).isEqualTo("lr-fan-1");
        assertThat(notifiedState.get()).isEqualTo(newState);

        deviceService.unsubscribeFromStateChanges(listener);
    }

    @Test
    void assignToArea_movesDeviceBetweenAreas() {
        // lr-light-1 starts in "living-room"
        List<Device> devices = deviceService.discoverDevices().join();
        Device device = devices.stream()
                .filter(d -> d.getId().equals("lr-light-1"))
                .findFirst().orElseThrow();

        assertThat(device.getAreaId()).isEqualTo("living-room");

        // Move to kitchen
        deviceService.assignToArea(device, "kitchen");

        assertThat(device.getAreaId()).isEqualTo("kitchen");

        // Verify old area no longer has the device
        var livingRoom = areaRepository.findById("living-room").orElseThrow();
        assertThat(livingRoom.getDeviceIds()).doesNotContain("lr-light-1");

        // Verify new area has the device
        var kitchen = areaRepository.findById("kitchen").orElseThrow();
        assertThat(kitchen.getDeviceIds()).contains("lr-light-1");
    }

    @Test
    void assignToArea_removesFromOldAreaWhenReassigned() {
        List<Device> devices = deviceService.discoverDevices().join();
        Device device = devices.stream()
                .filter(d -> d.getId().equals("kt-light-1"))
                .findFirst().orElseThrow();

        // Start in kitchen
        assertThat(device.getAreaId()).isEqualTo("kitchen");
        var kitchen = areaRepository.findById("kitchen").orElseThrow();
        assertThat(kitchen.getDeviceIds()).contains("kt-light-1");

        // Move to office
        deviceService.assignToArea(device, "office");

        assertThat(device.getAreaId()).isEqualTo("office");
        kitchen = areaRepository.findById("kitchen").orElseThrow();
        assertThat(kitchen.getDeviceIds()).doesNotContain("kt-light-1");
        var office = areaRepository.findById("office").orElseThrow();
        assertThat(office.getDeviceIds()).contains("kt-light-1");
    }

    @Test
    void getDevicesInArea_filtersCorrectly() {
        List<Device> livingRoomDevices = deviceService.getDevicesInArea("living-room");

        assertThat(livingRoomDevices).hasSize(6);
        assertThat(livingRoomDevices).allMatch(d -> "living-room".equals(d.getAreaId()));
    }

    @Test
    void getDevicesInArea_returnsEmptyForUnknownArea() {
        List<Device> devices = deviceService.getDevicesInArea("nonexistent");

        assertThat(devices).isEmpty();
    }

    @Test
    void controlDevice_fanOff() {
        FanState offState = FanState.off();
        deviceService.controlDevice("lr-fan-1", offState).join();

        DeviceState retrieved = deviceService.getDeviceState("lr-fan-1").join();
        assertThat(retrieved).isInstanceOf(FanState.class);
        FanState fanState = (FanState) retrieved;
        assertThat(fanState.on()).isFalse();
        assertThat(fanState.speed()).isEqualTo(0);
    }

    @Test
    void controlDevice_shadePosition() {
        ShadeState newPosition = ShadeState.atPosition(42);
        deviceService.controlDevice("lr-shade-1", newPosition).join();

        DeviceState retrieved = deviceService.getDeviceState("lr-shade-1").join();
        assertThat(retrieved).isInstanceOf(ShadeState.class);
        ShadeState shadeState = (ShadeState) retrieved;
        assertThat(shadeState.position()).isEqualTo(42);
    }
}
