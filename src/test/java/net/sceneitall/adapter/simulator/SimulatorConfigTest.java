package net.sceneitall.adapter.simulator;

import net.sceneitall.domain.model.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests for {@link SimulatorConfig} — parsing device configuration from JSON.
 */
class SimulatorConfigTest {

    @Test
    void loadDefault_returnsAllTenDevices() {
        SimulatorConfig config = SimulatorConfig.loadDefault();

        assertThat(config.entries()).hasSize(10);
    }

    @Test
    void loadDefault_containsExpectedDeviceIds() {
        SimulatorConfig config = SimulatorConfig.loadDefault();
        List<String> ids = config.entries().stream()
                .map(e -> e.device().getId())
                .toList();

        assertThat(ids).containsExactly(
                "sim-lr-light-1", "sim-lr-light-2", "sim-lr-fan", "sim-lr-shade-1",
                "sim-br-light", "sim-br-fan", "sim-br-shade",
                "sim-kt-light", "sim-of-light", "sim-of-shade"
        );
    }

    @Test
    void loadDefault_deviceTypes_areCorrect() {
        SimulatorConfig config = SimulatorConfig.loadDefault();
        var entries = config.entries();

        assertThat(entries.get(0).device().getType()).isEqualTo(DeviceType.DIMMABLE_LIGHT);
        assertThat(entries.get(1).device().getType()).isEqualTo(DeviceType.RGBW_LIGHT);
        assertThat(entries.get(2).device().getType()).isEqualTo(DeviceType.FAN);
        assertThat(entries.get(3).device().getType()).isEqualTo(DeviceType.SHADE);
        assertThat(entries.get(7).device().getType()).isEqualTo(DeviceType.SWITCHED_LIGHT);
    }

    @Test
    void loadDefault_lightStates_parsedCorrectly() {
        SimulatorConfig config = SimulatorConfig.loadDefault();
        var entries = config.entries();

        // Living Room Overhead: dimmable, on, brightness 80
        LightState lr1 = (LightState) entries.get(0).initialState();
        assertThat(lr1.on()).isTrue();
        assertThat(lr1.brightness()).isEqualTo(80);
        assertThat(lr1.color()).isNull();

        // Living Room Lamp: RGBW, on, brightness 60, color #FFE4B5
        LightState lr2 = (LightState) entries.get(1).initialState();
        assertThat(lr2.on()).isTrue();
        assertThat(lr2.brightness()).isEqualTo(60);
        assertThat(lr2.color()).isEqualTo("#FFE4B5");

        // Bedroom Light: off, brightness 0
        LightState br = (LightState) entries.get(4).initialState();
        assertThat(br.on()).isFalse();
        assertThat(br.brightness()).isEqualTo(0);
    }

    @Test
    void loadDefault_fanStates_parsedCorrectly() {
        SimulatorConfig config = SimulatorConfig.loadDefault();
        var entries = config.entries();

        // Ceiling Fan: on, speed 2
        FanState fan = (FanState) entries.get(2).initialState();
        assertThat(fan.on()).isTrue();
        assertThat(fan.speed()).isEqualTo(2);

        // Bedroom Fan: off, speed 0
        FanState brFan = (FanState) entries.get(5).initialState();
        assertThat(brFan.on()).isFalse();
        assertThat(brFan.speed()).isEqualTo(0);
    }

    @Test
    void loadDefault_shadeStates_parsedCorrectly() {
        SimulatorConfig config = SimulatorConfig.loadDefault();
        var entries = config.entries();

        // Front Window Shade: position 75
        ShadeState shade = (ShadeState) entries.get(3).initialState();
        assertThat(shade.position()).isEqualTo(75);

        // Bedroom Blinds: position 0
        ShadeState brShade = (ShadeState) entries.get(6).initialState();
        assertThat(brShade.position()).isEqualTo(0);

        // Office Blinds: position 50
        ShadeState ofShade = (ShadeState) entries.get(9).initialState();
        assertThat(ofShade.position()).isEqualTo(50);
    }

    @Test
    void loadDefault_areaIds_areSet() {
        SimulatorConfig config = SimulatorConfig.loadDefault();
        var entries = config.entries();

        assertThat(entries.get(0).device().getAreaId()).isEqualTo("living-room");
        assertThat(entries.get(4).device().getAreaId()).isEqualTo("bedroom");
        assertThat(entries.get(7).device().getAreaId()).isEqualTo("kitchen");
        assertThat(entries.get(8).device().getAreaId()).isEqualTo("office");
    }

    @Test
    void fromJson_parsesCustomConfig() {
        String json = """
                {
                  "devices": [
                    {
                      "id": "test-1",
                      "name": "Test Light",
                      "type": "SWITCHED_LIGHT",
                      "areaId": "test-area",
                      "state": { "type": "light", "on": false, "brightness": 0, "color": null }
                    }
                  ]
                }
                """;

        SimulatorConfig config = SimulatorConfig.fromJson(json);
        assertThat(config.entries()).hasSize(1);

        var entry = config.entries().get(0);
        assertThat(entry.device().getId()).isEqualTo("test-1");
        assertThat(entry.device().getName()).isEqualTo("Test Light");
        assertThat(entry.device().getType()).isEqualTo(DeviceType.SWITCHED_LIGHT);
        assertThat(entry.device().getAreaId()).isEqualTo("test-area");
        assertThat(entry.initialState()).isInstanceOf(LightState.class);
        assertThat(((LightState) entry.initialState()).on()).isFalse();
    }

    @Test
    void fromJson_missingDevicesArray_throwsException() {
        String json = """
                { "invalid": true }
                """;

        assertThatThrownBy(() -> SimulatorConfig.fromJson(json))
                .isInstanceOf(SimulatorConfig.SimulatorConfigException.class)
                .hasMessageContaining("devices");
    }

    @Test
    void fromJson_missingRequiredField_throwsException() {
        String json = """
                {
                  "devices": [
                    {
                      "name": "No ID Light",
                      "type": "SWITCHED_LIGHT",
                      "state": { "type": "light", "on": true, "brightness": 100 }
                    }
                  ]
                }
                """;

        assertThatThrownBy(() -> SimulatorConfig.fromJson(json))
                .isInstanceOf(SimulatorConfig.SimulatorConfigException.class)
                .hasMessageContaining("id");
    }

    @Test
    void fromJson_unknownDeviceType_throwsException() {
        String json = """
                {
                  "devices": [
                    {
                      "id": "bad-type",
                      "name": "Bad Type",
                      "type": "TELEPORTER",
                      "state": { "type": "light", "on": true, "brightness": 100 }
                    }
                  ]
                }
                """;

        assertThatThrownBy(() -> SimulatorConfig.fromJson(json))
                .isInstanceOf(SimulatorConfig.SimulatorConfigException.class)
                .hasMessageContaining("Unknown device type");
    }

    @Test
    void fromJson_missingState_throwsException() {
        String json = """
                {
                  "devices": [
                    {
                      "id": "no-state",
                      "name": "No State",
                      "type": "FAN"
                    }
                  ]
                }
                """;

        assertThatThrownBy(() -> SimulatorConfig.fromJson(json))
                .isInstanceOf(SimulatorConfig.SimulatorConfigException.class)
                .hasMessageContaining("state");
    }

    @Test
    void fromJson_emptyDevicesArray_returnsEmptyConfig() {
        String json = """
                { "devices": [] }
                """;

        SimulatorConfig config = SimulatorConfig.fromJson(json);
        assertThat(config.entries()).isEmpty();
    }

    @Test
    void fromJson_multipleDevices_preservesOrder() {
        String json = """
                {
                  "devices": [
                    {
                      "id": "dev-a",
                      "name": "Device A",
                      "type": "FAN",
                      "state": { "type": "fan", "on": true, "speed": 3 }
                    },
                    {
                      "id": "dev-b",
                      "name": "Device B",
                      "type": "SHADE",
                      "state": { "type": "shade", "position": 42 }
                    }
                  ]
                }
                """;

        SimulatorConfig config = SimulatorConfig.fromJson(json);
        assertThat(config.entries()).hasSize(2);
        assertThat(config.entries().get(0).device().getId()).isEqualTo("dev-a");
        assertThat(config.entries().get(1).device().getId()).isEqualTo("dev-b");

        FanState fanState = (FanState) config.entries().get(0).initialState();
        assertThat(fanState.speed()).isEqualTo(3);

        ShadeState shadeState = (ShadeState) config.entries().get(1).initialState();
        assertThat(shadeState.position()).isEqualTo(42);
    }
}
