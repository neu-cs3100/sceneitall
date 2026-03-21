package edu.northeastern.cs3100.sceneitall.adapter.homeassistant;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import edu.northeastern.cs3100.sceneitall.domain.model.Device;
import edu.northeastern.cs3100.sceneitall.domain.model.DeviceState;
import edu.northeastern.cs3100.sceneitall.domain.model.DeviceType;
import edu.northeastern.cs3100.sceneitall.domain.model.LightState;
import edu.northeastern.cs3100.sceneitall.domain.model.FanState;
import edu.northeastern.cs3100.sceneitall.domain.model.ShadeState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

class HomeAssistantDeviceGatewayTest {

    private WireMockServer wireMock;
    private HomeAssistantDeviceGateway gateway;

    @BeforeEach
    void setUp() {
        wireMock = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        wireMock.start();

        HomeAssistantConfig config = new HomeAssistantConfig(
                "http://localhost:" + wireMock.port(),
                "test-token-12345"
        );
        gateway = new HomeAssistantDeviceGateway(config);
    }

    @AfterEach
    void tearDown() {
        wireMock.stop();
    }

    @Test
    void discoverDevices_filtersToSupportedEntities() {
        String responseBody = """
                [
                    {
                        "entity_id": "light.living_room",
                        "state": "on",
                        "attributes": {
                            "friendly_name": "Living Room Light",
                            "brightness": 200,
                            "supported_color_modes": ["brightness"]
                        }
                    },
                    {
                        "entity_id": "fan.bedroom",
                        "state": "on",
                        "attributes": {
                            "friendly_name": "Bedroom Fan",
                            "percentage": 50
                        }
                    },
                    {
                        "entity_id": "cover.garage",
                        "state": "open",
                        "attributes": {
                            "friendly_name": "Garage Door",
                            "current_position": 100
                        }
                    },
                    {
                        "entity_id": "sensor.temperature",
                        "state": "72",
                        "attributes": {
                            "friendly_name": "Temperature Sensor",
                            "unit_of_measurement": "F"
                        }
                    },
                    {
                        "entity_id": "switch.porch",
                        "state": "off",
                        "attributes": {
                            "friendly_name": "Porch Switch"
                        }
                    }
                ]
                """;

        wireMock.stubFor(get(urlEqualTo("/api/states"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(responseBody)));

        List<Device> devices = gateway.discoverDevices().join();

        // Should only include light, fan, cover — not sensor or switch
        assertThat(devices).hasSize(3);
        assertThat(devices).extracting(Device::getId)
                .containsExactlyInAnyOrder("light.living_room", "fan.bedroom", "cover.garage");
    }

    @Test
    void discoverDevices_setsCorrectDeviceTypes() {
        String responseBody = """
                [
                    {
                        "entity_id": "light.dimmable",
                        "state": "on",
                        "attributes": {
                            "friendly_name": "Dimmable Light",
                            "supported_color_modes": ["brightness"]
                        }
                    },
                    {
                        "entity_id": "light.rgbw",
                        "state": "on",
                        "attributes": {
                            "friendly_name": "RGBW Light",
                            "supported_color_modes": ["rgbw"]
                        }
                    },
                    {
                        "entity_id": "light.simple",
                        "state": "on",
                        "attributes": {
                            "friendly_name": "Simple Switch Light"
                        }
                    }
                ]
                """;

        wireMock.stubFor(get(urlEqualTo("/api/states"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(responseBody)));

        List<Device> devices = gateway.discoverDevices().join();

        assertThat(devices).hasSize(3);
        Device dimmable = devices.stream().filter(d -> d.getId().equals("light.dimmable")).findFirst().orElseThrow();
        Device rgbw = devices.stream().filter(d -> d.getId().equals("light.rgbw")).findFirst().orElseThrow();
        Device simple = devices.stream().filter(d -> d.getId().equals("light.simple")).findFirst().orElseThrow();

        assertThat(dimmable.getType()).isEqualTo(DeviceType.DIMMABLE_LIGHT);
        assertThat(rgbw.getType()).isEqualTo(DeviceType.RGBW_LIGHT);
        assertThat(simple.getType()).isEqualTo(DeviceType.SWITCHED_LIGHT);
    }

    @Test
    void discoverDevices_sendsAuthorizationHeader() {
        wireMock.stubFor(get(urlEqualTo("/api/states"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withBody("[]")));

        gateway.discoverDevices().join();

        wireMock.verify(getRequestedFor(urlEqualTo("/api/states"))
                .withHeader("Authorization", equalTo("Bearer test-token-12345")));
    }

    @Test
    void queryState_light_parsesCorrectly() {
        String responseBody = """
                {
                    "entity_id": "light.living_room",
                    "state": "on",
                    "attributes": {
                        "brightness": 204,
                        "rgb_color": [255, 136, 0],
                        "friendly_name": "Living Room"
                    }
                }
                """;

        wireMock.stubFor(get(urlEqualTo("/api/states/light.living_room"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(responseBody)));

        DeviceState state = gateway.queryState("light.living_room").join();

        assertThat(state).isInstanceOf(LightState.class);
        LightState light = (LightState) state;
        assertThat(light.on()).isTrue();
        assertThat(light.brightness()).isEqualTo(80); // 204/2.55 ~ 80
        assertThat(light.color()).isEqualTo("#FF8800");
    }

    @Test
    void queryState_fan_parsesCorrectly() {
        String responseBody = """
                {
                    "entity_id": "fan.bedroom",
                    "state": "on",
                    "attributes": {
                        "percentage": 75,
                        "friendly_name": "Bedroom Fan"
                    }
                }
                """;

        wireMock.stubFor(get(urlEqualTo("/api/states/fan.bedroom"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(responseBody)));

        DeviceState state = gateway.queryState("fan.bedroom").join();

        assertThat(state).isInstanceOf(FanState.class);
        FanState fan = (FanState) state;
        assertThat(fan.on()).isTrue();
        assertThat(fan.speed()).isEqualTo(3); // 75/25 = 3
    }

    @Test
    void queryState_cover_parsesCorrectly() {
        String responseBody = """
                {
                    "entity_id": "cover.garage",
                    "state": "open",
                    "attributes": {
                        "current_position": 50,
                        "friendly_name": "Garage Door"
                    }
                }
                """;

        wireMock.stubFor(get(urlEqualTo("/api/states/cover.garage"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(responseBody)));

        DeviceState state = gateway.queryState("cover.garage").join();

        assertThat(state).isInstanceOf(ShadeState.class);
        ShadeState shade = (ShadeState) state;
        assertThat(shade.position()).isEqualTo(50);
    }

    @Test
    void sendCommand_lightOn_postsCorrectService() {
        wireMock.stubFor(post(urlEqualTo("/api/services/light/turn_on"))
                .willReturn(aResponse().withStatus(200)));

        LightState targetState = LightState.dimmable(true, 80);
        gateway.sendCommand("light.living_room", targetState).join();

        wireMock.verify(postRequestedFor(urlEqualTo("/api/services/light/turn_on"))
                .withHeader("Authorization", equalTo("Bearer test-token-12345"))
                .withRequestBody(containing("\"entity_id\":\"light.living_room\""))
                .withRequestBody(containing("\"brightness\":")));
    }

    @Test
    void sendCommand_lightOff_postsCorrectService() {
        wireMock.stubFor(post(urlEqualTo("/api/services/light/turn_off"))
                .willReturn(aResponse().withStatus(200)));

        LightState targetState = LightState.switched(false);
        gateway.sendCommand("light.living_room", targetState).join();

        wireMock.verify(postRequestedFor(urlEqualTo("/api/services/light/turn_off")));
    }

    @Test
    void sendCommand_fanOn_postsCorrectService() {
        wireMock.stubFor(post(urlEqualTo("/api/services/fan/turn_on"))
                .willReturn(aResponse().withStatus(200)));

        FanState targetState = FanState.atSpeed(3);
        gateway.sendCommand("fan.bedroom", targetState).join();

        wireMock.verify(postRequestedFor(urlEqualTo("/api/services/fan/turn_on"))
                .withRequestBody(containing("\"entity_id\":\"fan.bedroom\""))
                .withRequestBody(containing("\"percentage\":75")));
    }

    @Test
    void sendCommand_coverPosition_postsCorrectService() {
        wireMock.stubFor(post(urlEqualTo("/api/services/cover/set_cover_position"))
                .willReturn(aResponse().withStatus(200)));

        ShadeState targetState = ShadeState.atPosition(50);
        gateway.sendCommand("cover.garage", targetState).join();

        wireMock.verify(postRequestedFor(urlEqualTo("/api/services/cover/set_cover_position"))
                .withRequestBody(containing("\"entity_id\":\"cover.garage\""))
                .withRequestBody(containing("\"position\":50")));
    }

    @Test
    void sendCommand_notifiesListeners() {
        wireMock.stubFor(post(urlPathMatching("/api/services/.*"))
                .willReturn(aResponse().withStatus(200)));

        boolean[] notified = {false};
        gateway.subscribe((deviceId, newState) -> {
            if ("light.test".equals(deviceId)) {
                notified[0] = true;
            }
        });

        gateway.sendCommand("light.test", LightState.switched(true)).join();

        assertThat(notified[0]).isTrue();
    }

    @Test
    void subscribe_unsubscribe_lifecycle() {
        var listener = new edu.northeastern.cs3100.sceneitall.domain.port.DeviceStateListener() {
            int calls = 0;
            @Override
            public void onStateChanged(String deviceId, DeviceState newState) {
                calls++;
            }
        };

        gateway.subscribe(listener);
        gateway.unsubscribe(listener);

        wireMock.stubFor(post(urlPathMatching("/api/services/.*"))
                .willReturn(aResponse().withStatus(200)));

        gateway.sendCommand("light.test", LightState.switched(true)).join();
        assertThat(listener.calls).isZero();
    }
}
