package net.sceneitall.adapter.simulator;

import net.sceneitall.domain.model.*;
import net.sceneitall.domain.port.DeviceStateListener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.CompletionException;

import static org.assertj.core.api.Assertions.*;

/**
 * Tests for {@link SimulatorDeviceGateway}.
 */
class SimulatorDeviceGatewayTest {

    private SimulatorDeviceGateway gateway;

    @BeforeEach
    void setUp() {
        // Use default config
        gateway = new SimulatorDeviceGateway();
    }

    @AfterEach
    void tearDown() {
        if (gateway != null) {
            gateway.close();
        }
    }

    @Test
    void discoverDevices_returnsAllTenDefaultDevices() {
        List<Device> devices = gateway.discoverDevices().join();
        assertThat(devices).hasSize(10);
    }

    @Test
    void discoverDevices_containsExpectedDeviceIds() {
        List<Device> devices = gateway.discoverDevices().join();
        assertThat(devices).extracting(Device::getId)
                .containsExactly(
                        "sim-lr-light-1", "sim-lr-light-2", "sim-lr-fan", "sim-lr-shade-1",
                        "sim-br-light", "sim-br-fan", "sim-br-shade",
                        "sim-kt-light", "sim-of-light", "sim-of-shade"
                );
    }

    @Test
    void discoverDevices_setsCorrectDeviceTypes() {
        List<Device> devices = gateway.discoverDevices().join();

        Device dimmable = findDevice(devices, "sim-lr-light-1");
        assertThat(dimmable.getType()).isEqualTo(DeviceType.DIMMABLE_LIGHT);

        Device rgbw = findDevice(devices, "sim-lr-light-2");
        assertThat(rgbw.getType()).isEqualTo(DeviceType.RGBW_LIGHT);

        Device fan = findDevice(devices, "sim-lr-fan");
        assertThat(fan.getType()).isEqualTo(DeviceType.FAN);

        Device shade = findDevice(devices, "sim-lr-shade-1");
        assertThat(shade.getType()).isEqualTo(DeviceType.SHADE);

        Device switched = findDevice(devices, "sim-kt-light");
        assertThat(switched.getType()).isEqualTo(DeviceType.SWITCHED_LIGHT);
    }

    @Test
    void queryState_dimmableLight_returnsCorrectState() {
        DeviceState state = gateway.queryState("sim-lr-light-1").join();
        assertThat(state).isInstanceOf(LightState.class);
        LightState light = (LightState) state;
        assertThat(light.on()).isTrue();
        assertThat(light.brightness()).isEqualTo(80);
        assertThat(light.color()).isNull();
    }

    @Test
    void queryState_rgbwLight_returnsCorrectState() {
        DeviceState state = gateway.queryState("sim-lr-light-2").join();
        assertThat(state).isInstanceOf(LightState.class);
        LightState light = (LightState) state;
        assertThat(light.on()).isTrue();
        assertThat(light.brightness()).isEqualTo(60);
        assertThat(light.color()).isEqualTo("#FFE4B5");
    }

    @Test
    void queryState_fan_returnsCorrectState() {
        DeviceState state = gateway.queryState("sim-lr-fan").join();
        assertThat(state).isInstanceOf(FanState.class);
        FanState fan = (FanState) state;
        assertThat(fan.on()).isTrue();
        assertThat(fan.speed()).isEqualTo(2);
    }

    @Test
    void queryState_shade_returnsCorrectState() {
        DeviceState state = gateway.queryState("sim-lr-shade-1").join();
        assertThat(state).isInstanceOf(ShadeState.class);
        ShadeState shade = (ShadeState) state;
        assertThat(shade.position()).isEqualTo(75);
    }

    @Test
    void queryState_offLight_returnsOffState() {
        DeviceState state = gateway.queryState("sim-br-light").join();
        LightState light = (LightState) state;
        assertThat(light.on()).isFalse();
        assertThat(light.brightness()).isEqualTo(0);
    }

    @Test
    void queryState_unknownDevice_failsFuture() {
        assertThatThrownBy(() -> gateway.queryState("nonexistent").join())
                .isInstanceOf(CompletionException.class)
                .hasCauseInstanceOf(NoSuchElementException.class);
    }

    @Test
    void sendCommand_updatesState() {
        LightState newState = LightState.dimmable(true, 50);
        gateway.sendCommand("sim-lr-light-1", newState).join();

        DeviceState updated = gateway.queryState("sim-lr-light-1").join();
        assertThat(updated).isEqualTo(newState);
    }

    @Test
    void sendCommand_fanState_updatesCorrectly() {
        FanState newState = FanState.atSpeed(4);
        gateway.sendCommand("sim-lr-fan", newState).join();

        DeviceState updated = gateway.queryState("sim-lr-fan").join();
        assertThat(updated).isEqualTo(newState);
    }

    @Test
    void sendCommand_shadeState_updatesCorrectly() {
        ShadeState newState = ShadeState.atPosition(25);
        gateway.sendCommand("sim-lr-shade-1", newState).join();

        DeviceState updated = gateway.queryState("sim-lr-shade-1").join();
        assertThat(updated).isEqualTo(newState);
    }

    @Test
    void sendCommand_unknownDevice_failsFuture() {
        assertThatThrownBy(() ->
                gateway.sendCommand("nonexistent", LightState.switched(true)).join())
                .isInstanceOf(CompletionException.class)
                .hasCauseInstanceOf(NoSuchElementException.class);
    }

    @Test
    void sendCommand_logsStateChange() {
        int initialLogSize = gateway.getLogEntries().size();

        LightState newState = LightState.dimmable(true, 50);
        gateway.sendCommand("sim-lr-light-1", newState).join();

        List<DeviceStateLog> logs = gateway.getLogEntries();
        assertThat(logs.size()).isGreaterThan(initialLogSize);

        // Find the command log entry (last one)
        DeviceStateLog lastLog = logs.get(logs.size() - 1);
        assertThat(lastLog.deviceId()).isEqualTo("sim-lr-light-1");
        assertThat(lastLog.deviceName()).isEqualTo("Living Room Overhead");
        assertThat(lastLog.source()).isEqualTo("command");
        assertThat(lastLog.newState()).isEqualTo(newState);
        assertThat(lastLog.oldState()).isNotNull();
    }

    @Test
    void sendCommand_notifiesSubscribedListeners() {
        List<String> notifiedIds = new ArrayList<>();
        List<DeviceState> notifiedStates = new ArrayList<>();

        gateway.subscribe((deviceId, newState) -> {
            notifiedIds.add(deviceId);
            notifiedStates.add(newState);
        });

        LightState newState = LightState.dimmable(false, 0);
        gateway.sendCommand("sim-lr-light-1", newState).join();

        assertThat(notifiedIds).containsExactly("sim-lr-light-1");
        assertThat(notifiedStates).containsExactly(newState);
    }

    @Test
    void subscribe_unsubscribe_lifecycle() {
        var listener = new DeviceStateListener() {
            int calls = 0;
            @Override
            public void onStateChanged(String deviceId, DeviceState newState) {
                calls++;
            }
        };

        gateway.subscribe(listener);
        gateway.unsubscribe(listener);

        gateway.sendCommand("sim-lr-light-1", LightState.switched(false)).join();
        assertThat(listener.calls).isZero();
    }

    @Test
    void applyStateFromGui_updatesStateAndLogs() {
        LightState newState = LightState.dimmable(true, 33);
        gateway.applyStateFromGui("sim-lr-light-1", newState).join();

        DeviceState updated = gateway.queryState("sim-lr-light-1").join();
        assertThat(updated).isEqualTo(newState);

        DeviceStateLog lastLog = gateway.getLogEntries().get(gateway.getLogEntries().size() - 1);
        assertThat(lastLog.source()).isEqualTo("gui");
        assertThat(lastLog.deviceId()).isEqualTo("sim-lr-light-1");
    }

    @Test
    void applyStateFromGui_notifiesListeners() {
        List<String> notifiedIds = new ArrayList<>();
        gateway.subscribe((deviceId, newState) -> notifiedIds.add(deviceId));

        gateway.applyStateFromGui("sim-lr-fan", FanState.atSpeed(3)).join();

        assertThat(notifiedIds).containsExactly("sim-lr-fan");
    }

    @Test
    void initialLoad_createsInitLogEntries() {
        List<DeviceStateLog> logs = gateway.getLogEntries();

        // Should have one "init" log per device
        long initCount = logs.stream().filter(l -> "init".equals(l.source())).count();
        assertThat(initCount).isEqualTo(10);
    }

    @Test
    void logEntries_haveTimestamps() {
        List<DeviceStateLog> logs = gateway.getLogEntries();
        assertThat(logs).allSatisfy(log ->
                assertThat(log.timestamp()).isNotNull()
        );
    }

    @Test
    void logEntries_toString_isHumanReadable() {
        gateway.sendCommand("sim-lr-fan", FanState.atSpeed(3)).join();
        DeviceStateLog lastLog = gateway.getLogEntries().get(gateway.getLogEntries().size() - 1);

        String str = lastLog.toString();
        assertThat(str).contains("Ceiling Fan");
        assertThat(str).contains("sim-lr-fan");
        assertThat(str).contains("command");
        assertThat(str).contains("->");
    }

    @Test
    void logListener_receivesNewEntries() {
        List<DeviceStateLog> received = new ArrayList<>();
        gateway.addLogListener(received::add);

        gateway.sendCommand("sim-lr-light-1", LightState.switched(false)).join();

        assertThat(received).hasSize(1);
        assertThat(received.get(0).deviceId()).isEqualTo("sim-lr-light-1");
    }

    @Test
    void logListener_canBeRemoved() {
        List<DeviceStateLog> received = new ArrayList<>();
        var listener = (java.util.function.Consumer<DeviceStateLog>) received::add;
        gateway.addLogListener(listener);
        gateway.removeLogListener(listener);

        gateway.sendCommand("sim-lr-light-1", LightState.switched(false)).join();

        assertThat(received).isEmpty();
    }

    @Test
    void getAllDevices_returnsUnmodifiableMap() {
        var allDevices = gateway.getAllDevices();
        assertThat(allDevices).hasSize(10);
        assertThatThrownBy(() -> allDevices.put("new", new Device("new", "New", DeviceType.FAN)))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void getAllStates_returnsUnmodifiableMap() {
        var allStates = gateway.getAllStates();
        assertThat(allStates).hasSize(10);
        assertThatThrownBy(() -> allStates.put("new", FanState.off()))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void constructFromCustomConfig(@TempDir Path tempDir) throws IOException {
        String customJson = """
                {
                  "devices": [
                    {
                      "id": "custom-light",
                      "name": "Custom Light",
                      "type": "SWITCHED_LIGHT",
                      "areaId": "custom-area",
                      "state": { "type": "light", "on": true, "brightness": 100, "color": null }
                    },
                    {
                      "id": "custom-fan",
                      "name": "Custom Fan",
                      "type": "FAN",
                      "areaId": "custom-area",
                      "state": { "type": "fan", "on": false, "speed": 0 }
                    }
                  ]
                }
                """;

        Path configFile = tempDir.resolve("custom-devices.json");
        Files.writeString(configFile, customJson);

        try (var customGateway = new AutoCloseableGateway(new SimulatorDeviceGateway(configFile))) {
            List<Device> devices = customGateway.gw.discoverDevices().join();
            assertThat(devices).hasSize(2);
            assertThat(devices).extracting(Device::getId)
                    .containsExactly("custom-light", "custom-fan");

            DeviceState lightState = customGateway.gw.queryState("custom-light").join();
            assertThat(lightState).isInstanceOf(LightState.class);
            assertThat(((LightState) lightState).on()).isTrue();

            DeviceState fanState = customGateway.gw.queryState("custom-fan").join();
            assertThat(fanState).isInstanceOf(FanState.class);
            assertThat(((FanState) fanState).on()).isFalse();
        }
    }

    @Test
    void constructFromSimulatorConfig() {
        SimulatorConfig config = SimulatorConfig.fromJson("""
                {
                  "devices": [
                    {
                      "id": "cfg-shade",
                      "name": "Config Shade",
                      "type": "SHADE",
                      "areaId": "room",
                      "state": { "type": "shade", "position": 88 }
                    }
                  ]
                }
                """);

        var gw = new SimulatorDeviceGateway(config);
        try {
            List<Device> devices = gw.discoverDevices().join();
            assertThat(devices).hasSize(1);
            assertThat(devices.get(0).getId()).isEqualTo("cfg-shade");

            ShadeState state = (ShadeState) gw.queryState("cfg-shade").join();
            assertThat(state.position()).isEqualTo(88);
        } finally {
            gw.close();
        }
    }

    @Test
    void multipleCommands_allLogged() {
        int initialLogSize = gateway.getLogEntries().size();

        gateway.sendCommand("sim-lr-light-1", LightState.dimmable(true, 50)).join();
        gateway.sendCommand("sim-lr-light-1", LightState.dimmable(true, 75)).join();
        gateway.sendCommand("sim-lr-light-1", LightState.dimmable(false, 0)).join();

        List<DeviceStateLog> commandLogs = gateway.getLogEntries().stream()
                .skip(initialLogSize)
                .filter(l -> "command".equals(l.source()))
                .toList();

        assertThat(commandLogs).hasSize(3);

        // Verify chain: each old state matches previous new state
        assertThat(commandLogs.get(1).oldState()).isEqualTo(commandLogs.get(0).newState());
        assertThat(commandLogs.get(2).oldState()).isEqualTo(commandLogs.get(1).newState());
    }

    // Helper to find a device by id
    private Device findDevice(List<Device> devices, String id) {
        return devices.stream()
                .filter(d -> d.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Device not found: " + id));
    }

    // Wrapper for try-with-resources in tests
    private record AutoCloseableGateway(SimulatorDeviceGateway gw) implements AutoCloseable {
        @Override
        public void close() {
            gw.close();
        }
    }
}
