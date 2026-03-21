package net.sceneitall.adapter.homeassistant;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import net.sceneitall.domain.model.Device;
import net.sceneitall.domain.model.DeviceState;
import net.sceneitall.domain.model.DeviceType;
import net.sceneitall.domain.model.FanState;
import net.sceneitall.domain.model.LightState;
import net.sceneitall.domain.model.ShadeState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end integration test for the Home Assistant adapter.
 * Tests the full flow: discover -> query -> command -> verify
 * all against WireMock stubs that simulate a real HA instance.
 */
class HomeAssistantEndToEndTest {

    private WireMockServer wireMock;
    private HomeAssistantDeviceGateway gateway;

    private static final String AUTH_TOKEN = "e2e-test-token-abc123";

    @BeforeEach
    void setUp() {
        wireMock = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        wireMock.start();

        HomeAssistantConfig config = new HomeAssistantConfig(
                "http://localhost:" + wireMock.port(),
                AUTH_TOKEN
        );
        gateway = new HomeAssistantDeviceGateway(config);
    }

    @AfterEach
    void tearDown() {
        wireMock.stop();
    }

    @Test
    void fullFlow_discoverQueryCommandVerify() {
        // --- Step 1: Stub all HA endpoints ---

        // GET /api/states — returns a mix of supported and unsupported entities
        String statesResponse = """
                [
                    {
                        "entity_id": "light.kitchen_main",
                        "state": "on",
                        "attributes": {
                            "friendly_name": "Kitchen Main Light",
                            "brightness": 255,
                            "supported_color_modes": ["brightness"]
                        }
                    },
                    {
                        "entity_id": "light.living_room_rgbw",
                        "state": "on",
                        "attributes": {
                            "friendly_name": "Living Room RGBW",
                            "brightness": 153,
                            "rgb_color": [255, 100, 50],
                            "supported_color_modes": ["rgbw"]
                        }
                    },
                    {
                        "entity_id": "fan.bedroom_ceiling",
                        "state": "on",
                        "attributes": {
                            "friendly_name": "Bedroom Ceiling Fan",
                            "percentage": 50
                        }
                    },
                    {
                        "entity_id": "cover.living_room_shade",
                        "state": "open",
                        "attributes": {
                            "friendly_name": "Living Room Shade",
                            "current_position": 75
                        }
                    },
                    {
                        "entity_id": "sensor.outdoor_temp",
                        "state": "68",
                        "attributes": {
                            "friendly_name": "Outdoor Temperature",
                            "unit_of_measurement": "F"
                        }
                    },
                    {
                        "entity_id": "binary_sensor.front_door",
                        "state": "off",
                        "attributes": {
                            "friendly_name": "Front Door Sensor"
                        }
                    }
                ]
                """;

        wireMock.stubFor(get(urlEqualTo("/api/states"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(statesResponse)));

        // GET /api/states/{entity_id} — individual state queries
        wireMock.stubFor(get(urlEqualTo("/api/states/light.kitchen_main"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "entity_id": "light.kitchen_main",
                                    "state": "on",
                                    "attributes": {
                                        "friendly_name": "Kitchen Main Light",
                                        "brightness": 255,
                                        "supported_color_modes": ["brightness"]
                                    }
                                }
                                """)));

        wireMock.stubFor(get(urlEqualTo("/api/states/light.living_room_rgbw"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "entity_id": "light.living_room_rgbw",
                                    "state": "on",
                                    "attributes": {
                                        "friendly_name": "Living Room RGBW",
                                        "brightness": 153,
                                        "rgb_color": [255, 100, 50],
                                        "supported_color_modes": ["rgbw"]
                                    }
                                }
                                """)));

        wireMock.stubFor(get(urlEqualTo("/api/states/fan.bedroom_ceiling"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "entity_id": "fan.bedroom_ceiling",
                                    "state": "on",
                                    "attributes": {
                                        "friendly_name": "Bedroom Ceiling Fan",
                                        "percentage": 50
                                    }
                                }
                                """)));

        wireMock.stubFor(get(urlEqualTo("/api/states/cover.living_room_shade"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "entity_id": "cover.living_room_shade",
                                    "state": "open",
                                    "attributes": {
                                        "friendly_name": "Living Room Shade",
                                        "current_position": 75
                                    }
                                }
                                """)));

        // POST /api/services/* — command endpoints
        wireMock.stubFor(post(urlEqualTo("/api/services/light/turn_off"))
                .willReturn(aResponse().withStatus(200)));

        wireMock.stubFor(post(urlEqualTo("/api/services/fan/turn_on"))
                .willReturn(aResponse().withStatus(200)));

        wireMock.stubFor(post(urlEqualTo("/api/services/cover/set_cover_position"))
                .willReturn(aResponse().withStatus(200)));

        // --- Step 2: Discover devices ---

        List<Device> devices = gateway.discoverDevices().join();

        // Should only find light, fan, cover — not sensor or binary_sensor
        assertThat(devices).hasSize(4);
        assertThat(devices).extracting(Device::getId)
                .containsExactlyInAnyOrder(
                        "light.kitchen_main",
                        "light.living_room_rgbw",
                        "fan.bedroom_ceiling",
                        "cover.living_room_shade"
                );

        // Verify device types
        Device kitchenLight = findDevice(devices, "light.kitchen_main");
        assertThat(kitchenLight.getType()).isEqualTo(DeviceType.DIMMABLE_LIGHT);
        assertThat(kitchenLight.getName()).isEqualTo("Kitchen Main Light");

        Device rgbwLight = findDevice(devices, "light.living_room_rgbw");
        assertThat(rgbwLight.getType()).isEqualTo(DeviceType.RGBW_LIGHT);

        Device fan = findDevice(devices, "fan.bedroom_ceiling");
        assertThat(fan.getType()).isEqualTo(DeviceType.FAN);

        Device shade = findDevice(devices, "cover.living_room_shade");
        assertThat(shade.getType()).isEqualTo(DeviceType.SHADE);

        // --- Step 3: Query state of each discovered device ---

        DeviceState kitchenLightState = gateway.queryState("light.kitchen_main").join();
        assertThat(kitchenLightState).isInstanceOf(LightState.class);
        LightState kls = (LightState) kitchenLightState;
        assertThat(kls.on()).isTrue();
        assertThat(kls.brightness()).isEqualTo(100); // 255/2.55 = 100

        DeviceState rgbwState = gateway.queryState("light.living_room_rgbw").join();
        assertThat(rgbwState).isInstanceOf(LightState.class);
        LightState rgbwLs = (LightState) rgbwState;
        assertThat(rgbwLs.on()).isTrue();
        assertThat(rgbwLs.brightness()).isEqualTo(60); // 153/2.55 ~ 60
        assertThat(rgbwLs.color()).isEqualTo("#FF6432");

        DeviceState fanState = gateway.queryState("fan.bedroom_ceiling").join();
        assertThat(fanState).isInstanceOf(FanState.class);
        FanState fs = (FanState) fanState;
        assertThat(fs.on()).isTrue();
        assertThat(fs.speed()).isEqualTo(2); // 50/25 = 2

        DeviceState shadeState = gateway.queryState("cover.living_room_shade").join();
        assertThat(shadeState).isInstanceOf(ShadeState.class);
        ShadeState ss = (ShadeState) shadeState;
        assertThat(ss.position()).isEqualTo(75);

        // --- Step 4: Send commands ---

        // Turn off the kitchen light
        gateway.sendCommand("light.kitchen_main", LightState.switched(false)).join();

        // Set fan to speed 3
        gateway.sendCommand("fan.bedroom_ceiling", FanState.atSpeed(3)).join();

        // Adjust shade to 30%
        gateway.sendCommand("cover.living_room_shade", ShadeState.atPosition(30)).join();

        // --- Step 5: Verify all HTTP requests ---

        // Discovery request
        wireMock.verify(getRequestedFor(urlEqualTo("/api/states"))
                .withHeader("Authorization", equalTo("Bearer " + AUTH_TOKEN)));

        // Individual state queries
        wireMock.verify(getRequestedFor(urlEqualTo("/api/states/light.kitchen_main"))
                .withHeader("Authorization", equalTo("Bearer " + AUTH_TOKEN)));
        wireMock.verify(getRequestedFor(urlEqualTo("/api/states/light.living_room_rgbw"))
                .withHeader("Authorization", equalTo("Bearer " + AUTH_TOKEN)));
        wireMock.verify(getRequestedFor(urlEqualTo("/api/states/fan.bedroom_ceiling"))
                .withHeader("Authorization", equalTo("Bearer " + AUTH_TOKEN)));
        wireMock.verify(getRequestedFor(urlEqualTo("/api/states/cover.living_room_shade"))
                .withHeader("Authorization", equalTo("Bearer " + AUTH_TOKEN)));

        // Commands
        wireMock.verify(postRequestedFor(urlEqualTo("/api/services/light/turn_off"))
                .withHeader("Authorization", equalTo("Bearer " + AUTH_TOKEN))
                .withRequestBody(containing("\"entity_id\":\"light.kitchen_main\"")));

        wireMock.verify(postRequestedFor(urlEqualTo("/api/services/fan/turn_on"))
                .withHeader("Authorization", equalTo("Bearer " + AUTH_TOKEN))
                .withRequestBody(containing("\"entity_id\":\"fan.bedroom_ceiling\""))
                .withRequestBody(containing("\"percentage\":75")));

        wireMock.verify(postRequestedFor(urlEqualTo("/api/services/cover/set_cover_position"))
                .withHeader("Authorization", equalTo("Bearer " + AUTH_TOKEN))
                .withRequestBody(containing("\"entity_id\":\"cover.living_room_shade\""))
                .withRequestBody(containing("\"position\":30")));
    }

    @Test
    void fullFlow_listenerNotificationsAcrossMultipleCommands() {
        // Stub endpoints
        wireMock.stubFor(post(urlPathMatching("/api/services/.*"))
                .willReturn(aResponse().withStatus(200)));

        // Track listener notifications
        var notifications = new java.util.concurrent.CopyOnWriteArrayList<String>();
        gateway.subscribe((deviceId, newState) -> notifications.add(deviceId));

        // Send multiple commands
        gateway.sendCommand("light.test1", LightState.switched(true)).join();
        gateway.sendCommand("fan.test2", FanState.atSpeed(2)).join();
        gateway.sendCommand("cover.test3", ShadeState.atPosition(50)).join();

        assertThat(notifications).containsExactly("light.test1", "fan.test2", "cover.test3");

        // Unsubscribe and verify no more notifications
        gateway.unsubscribe((deviceId, newState) -> {});
        // The original listener is still active
        gateway.sendCommand("light.test4", LightState.switched(false)).join();
        assertThat(notifications).hasSize(4);
    }

    @Test
    void fullFlow_discoverWithUnavailableDevice() {
        String statesResponse = """
                [
                    {
                        "entity_id": "light.available_light",
                        "state": "on",
                        "attributes": {
                            "friendly_name": "Available Light",
                            "supported_color_modes": ["brightness"]
                        }
                    },
                    {
                        "entity_id": "light.unavailable_light",
                        "state": "unavailable",
                        "attributes": {
                            "friendly_name": "Unavailable Light"
                        }
                    }
                ]
                """;

        wireMock.stubFor(get(urlEqualTo("/api/states"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(statesResponse)));

        List<Device> devices = gateway.discoverDevices().join();

        assertThat(devices).hasSize(2);

        Device available = findDevice(devices, "light.available_light");
        assertThat(available.isAvailable()).isTrue();

        Device unavailable = findDevice(devices, "light.unavailable_light");
        assertThat(unavailable.isAvailable()).isFalse();
    }

    @Test
    void fullFlow_allContentTypeHeadersPresent() {
        wireMock.stubFor(get(urlEqualTo("/api/states"))
                .willReturn(aResponse().withStatus(200).withBody("[]")));
        wireMock.stubFor(post(urlPathMatching("/api/services/.*"))
                .willReturn(aResponse().withStatus(200)));

        gateway.discoverDevices().join();
        gateway.sendCommand("light.test", LightState.switched(true)).join();

        wireMock.verify(getRequestedFor(urlEqualTo("/api/states"))
                .withHeader("Content-Type", equalTo("application/json")));
        wireMock.verify(postRequestedFor(urlPathMatching("/api/services/.*"))
                .withHeader("Content-Type", equalTo("application/json")));
    }

    private Device findDevice(List<Device> devices, String id) {
        return devices.stream()
                .filter(d -> d.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Device not found: " + id));
    }
}
