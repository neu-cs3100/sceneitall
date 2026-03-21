package edu.northeastern.cs3100.sceneitall.ui.viewmodel;

import edu.northeastern.cs3100.sceneitall.adapter.inmemory.InMemoryAreaRepository;
import edu.northeastern.cs3100.sceneitall.adapter.inmemory.InMemoryDeviceGateway;
import edu.northeastern.cs3100.sceneitall.domain.model.*;
import edu.northeastern.cs3100.sceneitall.domain.port.AreaRepository;
import edu.northeastern.cs3100.sceneitall.domain.service.AreaService;
import edu.northeastern.cs3100.sceneitall.domain.service.DeviceService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

class DeviceControlViewModelTest {

    private InMemoryDeviceGateway gateway;
    private AreaRepository areaRepository;
    private DeviceService deviceService;
    private AreaService areaService;
    private DeviceControlViewModel viewModel;
    private List<Device> devices;

    @BeforeEach
    void setUp() {
        gateway = new InMemoryDeviceGateway();
        areaRepository = new InMemoryAreaRepository();
        deviceService = new DeviceService(gateway, areaRepository);
        areaService = new AreaService(areaRepository);
        viewModel = new DeviceControlViewModel(deviceService, areaService);
        devices = deviceService.discoverDevices().join();
    }

    // --- Type detection tests ---

    @Test
    void loadDevice_dimmableLight_setsCorrectFlags() {
        Device dimmable = findDevice("lr-light-1");
        viewModel.loadDevice(dimmable);

        assertThat(viewModel.isLightProperty().get()).isTrue();
        assertThat(viewModel.isDimmableProperty().get()).isTrue();
        assertThat(viewModel.isRgbwProperty().get()).isFalse();
        assertThat(viewModel.isFanProperty().get()).isFalse();
        assertThat(viewModel.isShadeProperty().get()).isFalse();
        assertThat(viewModel.deviceTypeLabelProperty().get()).isEqualTo("Dimmable Light");
    }

    @Test
    void loadDevice_rgbwLight_setsCorrectFlags() {
        Device rgbw = findDevice("lr-light-2");
        viewModel.loadDevice(rgbw);

        assertThat(viewModel.isLightProperty().get()).isTrue();
        assertThat(viewModel.isDimmableProperty().get()).isTrue();
        assertThat(viewModel.isRgbwProperty().get()).isTrue();
        assertThat(viewModel.isFanProperty().get()).isFalse();
        assertThat(viewModel.isShadeProperty().get()).isFalse();
        assertThat(viewModel.deviceTypeLabelProperty().get()).isEqualTo("RGBW Light");
    }

    @Test
    void loadDevice_switchedLight_setsCorrectFlags() {
        Device switched = findDevice("lr-light-3");
        viewModel.loadDevice(switched);

        assertThat(viewModel.isLightProperty().get()).isTrue();
        assertThat(viewModel.isDimmableProperty().get()).isFalse();
        assertThat(viewModel.isRgbwProperty().get()).isFalse();
    }

    @Test
    void loadDevice_fan_setsCorrectFlags() {
        Device fan = findDevice("lr-fan-1");
        viewModel.loadDevice(fan);

        assertThat(viewModel.isFanProperty().get()).isTrue();
        assertThat(viewModel.isLightProperty().get()).isFalse();
        assertThat(viewModel.isShadeProperty().get()).isFalse();
        assertThat(viewModel.deviceTypeLabelProperty().get()).isEqualTo("Fan");
    }

    @Test
    void loadDevice_shade_setsCorrectFlags() {
        Device shade = findDevice("lr-shade-1");
        viewModel.loadDevice(shade);

        assertThat(viewModel.isShadeProperty().get()).isTrue();
        assertThat(viewModel.isLightProperty().get()).isFalse();
        assertThat(viewModel.isFanProperty().get()).isFalse();
        assertThat(viewModel.deviceTypeLabelProperty().get()).isEqualTo("Shade");
    }

    // --- State binding tests ---

    @Test
    void loadDevice_dimmableLight_bindsState() {
        Device dimmable = findDevice("lr-light-1");
        viewModel.loadDevice(dimmable);

        // lr-light-1 is dimmable(true, 80)
        assertThat(viewModel.powerOnProperty().get()).isTrue();
        assertThat(viewModel.brightnessProperty().get()).isEqualTo(80);
    }

    @Test
    void loadDevice_rgbwLight_bindsColorState() {
        Device rgbw = findDevice("lr-light-2");
        viewModel.loadDevice(rgbw);

        // lr-light-2 is rgbw(true, 60, "#FFE4B5")
        assertThat(viewModel.powerOnProperty().get()).isTrue();
        assertThat(viewModel.brightnessProperty().get()).isEqualTo(60);
        assertThat(viewModel.colorHexProperty().get()).isEqualTo("#FFE4B5");
    }

    @Test
    void loadDevice_fan_bindsSpeedState() {
        Device fan = findDevice("lr-fan-1");
        viewModel.loadDevice(fan);

        // lr-fan-1 is atSpeed(2)
        assertThat(viewModel.powerOnProperty().get()).isTrue();
        assertThat(viewModel.fanSpeedProperty().get()).isEqualTo(2);
    }

    @Test
    void loadDevice_fanOff_bindsOffState() {
        Device fan = findDevice("br-fan-1");
        viewModel.loadDevice(fan);

        // br-fan-1 is off()
        assertThat(viewModel.powerOnProperty().get()).isFalse();
        assertThat(viewModel.fanSpeedProperty().get()).isEqualTo(0);
    }

    @Test
    void loadDevice_shade_bindsPositionState() {
        Device shade = findDevice("lr-shade-1");
        viewModel.loadDevice(shade);

        // lr-shade-1 is atPosition(75)
        assertThat(viewModel.shadePositionProperty().get()).isEqualTo(75);
        assertThat(viewModel.shadePositionLabelProperty().get()).isEqualTo("75%");
    }

    @Test
    void loadDevice_shadeClosed_showsClosedLabel() {
        Device shade = findDevice("br-shade-1");
        viewModel.loadDevice(shade);

        // br-shade-1 is closed()
        assertThat(viewModel.shadePositionProperty().get()).isEqualTo(0);
        assertThat(viewModel.shadePositionLabelProperty().get()).isEqualTo("Closed");
    }

    @Test
    void loadDevice_shadeOpen_showsOpenLabel() {
        Device shade = findDevice("lr-shade-2");
        viewModel.loadDevice(shade);

        // lr-shade-2 is open() = 100
        assertThat(viewModel.shadePositionProperty().get()).isEqualTo(100);
        assertThat(viewModel.shadePositionLabelProperty().get()).isEqualTo("Open");
    }

    // --- Control tests ---

    @Test
    void togglePower_switchesLightOnOff() {
        Device switched = findDevice("lr-light-3");
        viewModel.loadDevice(switched);

        // lr-light-3 is switched(false)
        assertThat(viewModel.powerOnProperty().get()).isFalse();

        viewModel.togglePower();
        assertThat(viewModel.powerOnProperty().get()).isTrue();

        // Verify the command was sent
        DeviceState state = gateway.queryState("lr-light-3").join();
        assertThat(state).isInstanceOf(LightState.class);
        assertThat(((LightState) state).on()).isTrue();
    }

    @Test
    void togglePower_switchesFanOnOff() {
        Device fan = findDevice("br-fan-1");
        viewModel.loadDevice(fan);

        // br-fan-1 starts off
        assertThat(viewModel.powerOnProperty().get()).isFalse();

        // Set speed before toggling on (fan needs speed >= 1 when on)
        viewModel.fanSpeedProperty().set(2);
        viewModel.togglePower();

        assertThat(viewModel.powerOnProperty().get()).isTrue();

        DeviceState state = gateway.queryState("br-fan-1").join();
        assertThat(state).isInstanceOf(FanState.class);
        FanState fanState = (FanState) state;
        assertThat(fanState.on()).isTrue();
        assertThat(fanState.speed()).isEqualTo(2);
    }

    @Test
    void applyControl_sendsBrightnessCommand() {
        Device dimmable = findDevice("lr-light-1");
        viewModel.loadDevice(dimmable);

        viewModel.brightnessProperty().set(50);
        viewModel.applyControl();

        DeviceState state = gateway.queryState("lr-light-1").join();
        assertThat(state).isInstanceOf(LightState.class);
        assertThat(((LightState) state).brightness()).isEqualTo(50);
    }

    @Test
    void applyControl_sendsColorCommand() {
        Device rgbw = findDevice("lr-light-2");
        viewModel.loadDevice(rgbw);

        viewModel.colorHexProperty().set("#00FF00");
        viewModel.applyControl();

        DeviceState state = gateway.queryState("lr-light-2").join();
        assertThat(state).isInstanceOf(LightState.class);
        assertThat(((LightState) state).color()).isEqualTo("#00FF00");
    }

    @Test
    void applyControl_sendsShadePosition() {
        Device shade = findDevice("lr-shade-1");
        viewModel.loadDevice(shade);

        viewModel.shadePositionProperty().set(30);
        viewModel.applyControl();

        DeviceState state = gateway.queryState("lr-shade-1").join();
        assertThat(state).isInstanceOf(ShadeState.class);
        assertThat(((ShadeState) state).position()).isEqualTo(30);
    }

    @Test
    void applyControl_sendsFanSpeed() {
        Device fan = findDevice("lr-fan-1");
        viewModel.loadDevice(fan);

        viewModel.fanSpeedProperty().set(3);
        viewModel.applyControl();

        DeviceState state = gateway.queryState("lr-fan-1").join();
        assertThat(state).isInstanceOf(FanState.class);
        assertThat(((FanState) state).speed()).isEqualTo(3);
    }

    // --- Real-time state updates ---

    @Test
    void stateListener_updatesOnExternalChange() {
        Device dimmable = findDevice("lr-light-1");
        viewModel.loadDevice(dimmable);

        assertThat(viewModel.brightnessProperty().get()).isEqualTo(80);

        // Simulate external state change via gateway
        gateway.sendCommand("lr-light-1", LightState.dimmable(true, 42)).join();

        assertThat(viewModel.brightnessProperty().get()).isEqualTo(42);
    }

    @Test
    void stateListener_ignoresChangesForOtherDevices() {
        Device dimmable = findDevice("lr-light-1");
        viewModel.loadDevice(dimmable);

        int originalBrightness = viewModel.brightnessProperty().get();

        // Change a different device
        gateway.sendCommand("kt-light-1", LightState.dimmable(false, 0)).join();

        // Our device's brightness should not change
        assertThat(viewModel.brightnessProperty().get()).isEqualTo(originalBrightness);
    }

    // --- Device info / save tests ---

    @Test
    void loadDevice_setsDeviceInfo() {
        Device device = findDevice("lr-light-1");
        viewModel.loadDevice(device);

        assertThat(viewModel.deviceNameProperty().get()).isEqualTo("Living Room Overhead");
        assertThat(viewModel.deviceAvailableProperty().get()).isTrue();
    }

    @Test
    void saveChanges_updatesDeviceName() {
        Device device = findDevice("lr-light-1");
        viewModel.loadDevice(device);

        viewModel.deviceNameProperty().set("New Name");
        viewModel.saveChanges();

        assertThat(device.getName()).isEqualTo("New Name");
        assertThat(viewModel.statusMessageProperty().get()).containsIgnoringCase("saved");
    }

    @Test
    void saveChanges_failsWithEmptyName() {
        Device device = findDevice("lr-light-1");
        viewModel.loadDevice(device);

        viewModel.deviceNameProperty().set("");
        viewModel.saveChanges();

        assertThat(viewModel.errorMessageProperty().get()).containsIgnoringCase("empty");
    }

    @Test
    void saveChanges_reassignsArea() {
        Device device = findDevice("lr-light-1");
        viewModel.loadDevice(device);

        Area office = viewModel.getAvailableAreas().stream()
                .filter(a -> a.getId().equals("office"))
                .findFirst().orElseThrow();

        viewModel.selectedAreaProperty().set(office);
        viewModel.saveChanges();

        assertThat(device.getAreaId()).isEqualTo("office");
    }

    @Test
    void dispose_unsubscribesFromStateChanges() {
        Device device = findDevice("lr-light-1");
        viewModel.loadDevice(device);

        viewModel.dispose();

        // After dispose, external changes should not update the VM
        int brightnessBeforeChange = viewModel.brightnessProperty().get();
        gateway.sendCommand("lr-light-1", LightState.dimmable(true, 99)).join();

        assertThat(viewModel.brightnessProperty().get()).isEqualTo(brightnessBeforeChange);
    }

    // --- Shade position label tests ---

    @Test
    void shadePositionLabel_updatesOnPositionChange() {
        Device shade = findDevice("lr-shade-1");
        viewModel.loadDevice(shade);

        viewModel.shadePositionProperty().set(0);
        assertThat(viewModel.shadePositionLabelProperty().get()).isEqualTo("Closed");

        viewModel.shadePositionProperty().set(50);
        assertThat(viewModel.shadePositionLabelProperty().get()).isEqualTo("50%");

        viewModel.shadePositionProperty().set(100);
        assertThat(viewModel.shadePositionLabelProperty().get()).isEqualTo("Open");
    }

    // Helper
    private Device findDevice(String id) {
        return devices.stream()
                .filter(d -> d.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Device not found: " + id));
    }
}
