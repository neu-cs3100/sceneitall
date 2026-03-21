package net.sceneitall.adapter.lutron;

import net.sceneitall.domain.model.Device;
import net.sceneitall.domain.model.DeviceState;
import net.sceneitall.domain.model.DeviceType;
import net.sceneitall.domain.model.FanState;
import net.sceneitall.domain.model.LightState;
import net.sceneitall.domain.model.ShadeState;
import net.sceneitall.domain.port.DeviceStateListener;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.*;

class LutronLeapDeviceGatewayTest {

    @Mock
    private LutronLeapConnection mockConnection;

    private LutronLeapDeviceGateway gateway;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        gateway = new LutronLeapDeviceGateway(mockConnection);
    }

    // --- discoverDevices tests ---

    @Test
    void discoverDevices_parsesZonesAndDevices() throws Exception {
        when(mockConnection.isConnected()).thenReturn(true);

        String zoneResponse = """
                {"CommuniqueType":"ReadResponse","Header":{"Url":"/zone","StatusCode":200},"Body":{"Zones":[{"href":"/zone/1","Name":"Living Room Dimmer","Category":{"Type":"Dimmed"}},{"href":"/zone/2","Name":"Bedroom Shade","Category":{"Type":"Shade"}}]}}
                """.trim();

        String deviceResponse = """
                {"CommuniqueType":"ReadResponse","Header":{"Url":"/device","StatusCode":200},"Body":{"Devices":[]}}
                """.trim();

        when(mockConnection.sendAndReceive(contains("/zone")))
                .thenReturn(zoneResponse);
        when(mockConnection.sendAndReceive(contains("/device")))
                .thenReturn(deviceResponse);

        List<Device> devices = gateway.discoverDevices().join();

        assertThat(devices).hasSize(2);

        Device dimmer = devices.stream()
                .filter(d -> d.getName().equals("Living Room Dimmer"))
                .findFirst().orElseThrow();
        assertThat(dimmer.getType()).isEqualTo(DeviceType.DIMMABLE_LIGHT);
        assertThat(dimmer.getId()).isEqualTo("lutron-zone-1");
        assertThat(dimmer.isAvailable()).isTrue();

        Device shade = devices.stream()
                .filter(d -> d.getName().equals("Bedroom Shade"))
                .findFirst().orElseThrow();
        assertThat(shade.getType()).isEqualTo(DeviceType.SHADE);
        assertThat(shade.getId()).isEqualTo("lutron-zone-2");
    }

    @Test
    void discoverDevices_mergesDeviceEndpointWithoutDuplicates() throws Exception {
        when(mockConnection.isConnected()).thenReturn(true);

        String zoneResponse = """
                {"CommuniqueType":"ReadResponse","Header":{"Url":"/zone","StatusCode":200},"Body":{"Zones":[{"href":"/zone/1","Name":"Living Room Dimmer","Category":{"Type":"Dimmed"}}]}}
                """.trim();

        // Device endpoint returns a device that is NOT already in zones
        String deviceResponse = """
                {"CommuniqueType":"ReadResponse","Header":{"Url":"/device","StatusCode":200},"Body":{"Devices":[{"href":"/device/5","Name":"Bridge Device","DeviceType":"Dimmer"}]}}
                """.trim();

        when(mockConnection.sendAndReceive(contains("/zone")))
                .thenReturn(zoneResponse);
        when(mockConnection.sendAndReceive(contains("/device")))
                .thenReturn(deviceResponse);

        List<Device> devices = gateway.discoverDevices().join();

        // Should have zone device + bridge device = 2
        assertThat(devices).hasSize(2);
        assertThat(devices).extracting(Device::getId)
                .containsExactlyInAnyOrder("lutron-zone-1", "lutron-device-5");
    }

    @Test
    void discoverDevices_emptyZonesAndDevices() throws Exception {
        when(mockConnection.isConnected()).thenReturn(true);

        String zoneResponse = """
                {"CommuniqueType":"ReadResponse","Header":{"Url":"/zone","StatusCode":200},"Body":{"Zones":[]}}
                """.trim();
        String deviceResponse = """
                {"CommuniqueType":"ReadResponse","Header":{"Url":"/device","StatusCode":200},"Body":{"Devices":[]}}
                """.trim();

        when(mockConnection.sendAndReceive(contains("/zone")))
                .thenReturn(zoneResponse);
        when(mockConnection.sendAndReceive(contains("/device")))
                .thenReturn(deviceResponse);

        List<Device> devices = gateway.discoverDevices().join();

        assertThat(devices).isEmpty();
    }

    // --- queryState tests ---

    @Test
    void queryState_dimmedLight_parsesLevel() throws Exception {
        // First discover so the device type is cached
        populateDiscoveredDevices();

        String statusResponse = """
                {"CommuniqueType":"ReadResponse","Header":{"Url":"/zone/1/status","StatusCode":200},"Body":{"ZoneStatus":{"Zone":{"href":"/zone/1"},"Level":75}}}
                """.trim();

        // Reset and set up for queryState
        reset(mockConnection);
        when(mockConnection.isConnected()).thenReturn(true);
        when(mockConnection.sendAndReceive(anyString())).thenReturn(statusResponse);

        DeviceState state = gateway.queryState("lutron-zone-1").join();

        assertThat(state).isInstanceOf(LightState.class);
        LightState light = (LightState) state;
        assertThat(light.on()).isTrue();
        assertThat(light.brightness()).isEqualTo(75);
    }

    @Test
    void queryState_shade_parsesLevel() throws Exception {
        populateDiscoveredDevices();

        String statusResponse = """
                {"CommuniqueType":"ReadResponse","Header":{"Url":"/zone/2/status","StatusCode":200},"Body":{"ZoneStatus":{"Zone":{"href":"/zone/2"},"Level":50}}}
                """.trim();

        reset(mockConnection);
        when(mockConnection.isConnected()).thenReturn(true);
        when(mockConnection.sendAndReceive(anyString())).thenReturn(statusResponse);

        DeviceState state = gateway.queryState("lutron-zone-2").join();

        assertThat(state).isInstanceOf(ShadeState.class);
        ShadeState shade = (ShadeState) state;
        assertThat(shade.position()).isEqualTo(50);
    }

    @Test
    void queryState_zeroLevel_meansOff() throws Exception {
        populateDiscoveredDevices();

        String statusResponse = """
                {"CommuniqueType":"ReadResponse","Header":{"Url":"/zone/1/status","StatusCode":200},"Body":{"ZoneStatus":{"Zone":{"href":"/zone/1"},"Level":0}}}
                """.trim();

        reset(mockConnection);
        when(mockConnection.isConnected()).thenReturn(true);
        when(mockConnection.sendAndReceive(anyString())).thenReturn(statusResponse);

        DeviceState state = gateway.queryState("lutron-zone-1").join();

        assertThat(state).isInstanceOf(LightState.class);
        LightState light = (LightState) state;
        assertThat(light.on()).isFalse();
        assertThat(light.brightness()).isEqualTo(0);
    }

    // --- sendCommand tests ---

    @Test
    void sendCommand_sendsGoToLevelAndNotifiesListeners() throws Exception {
        when(mockConnection.isConnected()).thenReturn(true);

        String commandResponse = """
                {"CommuniqueType":"CreateResponse","Header":{"Url":"/zone/1/commandprocessor","StatusCode":200},"Body":{}}
                """.trim();
        when(mockConnection.sendAndReceive(anyString())).thenReturn(commandResponse);

        AtomicReference<String> notifiedDeviceId = new AtomicReference<>();
        AtomicReference<DeviceState> notifiedState = new AtomicReference<>();

        gateway.subscribe((deviceId, newState) -> {
            notifiedDeviceId.set(deviceId);
            notifiedState.set(newState);
        });

        LightState targetState = LightState.dimmable(true, 80);
        gateway.sendCommand("lutron-zone-1", targetState).join();

        // Verify the message sent contains GoToLevel
        ArgumentCaptor<String> messageCaptor = ArgumentCaptor.forClass(String.class);
        verify(mockConnection).sendAndReceive(messageCaptor.capture());
        String sentMessage = messageCaptor.getValue();
        assertThat(sentMessage).contains("CreateRequest");
        assertThat(sentMessage).contains("/zone/1/commandprocessor");
        assertThat(sentMessage).contains("GoToLevel");

        // Verify listener was notified
        assertThat(notifiedDeviceId.get()).isEqualTo("lutron-zone-1");
        assertThat(notifiedState.get()).isEqualTo(targetState);
    }

    @Test
    void sendCommand_fanSpeed_sendsCorrectLevel() throws Exception {
        when(mockConnection.isConnected()).thenReturn(true);

        String commandResponse = """
                {"CommuniqueType":"CreateResponse","Header":{"Url":"/zone/3/commandprocessor","StatusCode":200},"Body":{}}
                """.trim();
        when(mockConnection.sendAndReceive(anyString())).thenReturn(commandResponse);

        FanState targetState = FanState.atSpeed(3);
        gateway.sendCommand("lutron-zone-3", targetState).join();

        ArgumentCaptor<String> messageCaptor = ArgumentCaptor.forClass(String.class);
        verify(mockConnection).sendAndReceive(messageCaptor.capture());
        String sentMessage = messageCaptor.getValue();
        // Fan speed 3 * 25 = 75
        assertThat(sentMessage).contains("\"Value\":75");
    }

    @Test
    void sendCommand_shadePosition_sendsCorrectLevel() throws Exception {
        when(mockConnection.isConnected()).thenReturn(true);

        String commandResponse = """
                {"CommuniqueType":"CreateResponse","Header":{"Url":"/zone/2/commandprocessor","StatusCode":200},"Body":{}}
                """.trim();
        when(mockConnection.sendAndReceive(anyString())).thenReturn(commandResponse);

        ShadeState targetState = ShadeState.atPosition(60);
        gateway.sendCommand("lutron-zone-2", targetState).join();

        ArgumentCaptor<String> messageCaptor = ArgumentCaptor.forClass(String.class);
        verify(mockConnection).sendAndReceive(messageCaptor.capture());
        String sentMessage = messageCaptor.getValue();
        assertThat(sentMessage).contains("\"Value\":60");
    }

    @Test
    void sendCommand_errorStatus_throwsException() throws Exception {
        when(mockConnection.isConnected()).thenReturn(true);

        String errorResponse = """
                {"CommuniqueType":"CreateResponse","Header":{"Url":"/zone/1/commandprocessor","StatusCode":500},"Body":{}}
                """.trim();
        when(mockConnection.sendAndReceive(anyString())).thenReturn(errorResponse);

        assertThatThrownBy(() ->
                gateway.sendCommand("lutron-zone-1", LightState.dimmable(true, 50)).join()
        ).isInstanceOf(CompletionException.class)
                .hasCauseInstanceOf(RuntimeException.class)
                .hasMessageContaining("LEAP command failed with status: 500");
    }

    @Test
    void sendCommand_turnOffLight_sendsZeroLevel() throws Exception {
        when(mockConnection.isConnected()).thenReturn(true);

        String commandResponse = """
                {"CommuniqueType":"CreateResponse","Header":{"Url":"/zone/1/commandprocessor","StatusCode":200},"Body":{}}
                """.trim();
        when(mockConnection.sendAndReceive(anyString())).thenReturn(commandResponse);

        LightState offState = LightState.dimmable(false, 0);
        gateway.sendCommand("lutron-zone-1", offState).join();

        ArgumentCaptor<String> messageCaptor = ArgumentCaptor.forClass(String.class);
        verify(mockConnection).sendAndReceive(messageCaptor.capture());
        String sentMessage = messageCaptor.getValue();
        assertThat(sentMessage).contains("\"Value\":0");
    }

    // --- subscribe/unsubscribe lifecycle ---

    @Test
    void subscribe_unsubscribe_lifecycle() throws Exception {
        when(mockConnection.isConnected()).thenReturn(true);

        String commandResponse = """
                {"CommuniqueType":"CreateResponse","Header":{"Url":"/zone/1/commandprocessor","StatusCode":200},"Body":{}}
                """.trim();
        when(mockConnection.sendAndReceive(anyString())).thenReturn(commandResponse);

        AtomicInteger callCount = new AtomicInteger(0);
        DeviceStateListener listener = (deviceId, newState) -> callCount.incrementAndGet();

        gateway.subscribe(listener);
        gateway.sendCommand("lutron-zone-1", LightState.switched(true)).join();
        assertThat(callCount.get()).isEqualTo(1);

        gateway.unsubscribe(listener);
        gateway.sendCommand("lutron-zone-1", LightState.switched(false)).join();
        assertThat(callCount.get()).isEqualTo(1); // Not incremented after unsubscribe
    }

    @Test
    void subscribe_multipleListeners_allNotified() throws Exception {
        when(mockConnection.isConnected()).thenReturn(true);

        String commandResponse = """
                {"CommuniqueType":"CreateResponse","Header":{"Url":"/zone/1/commandprocessor","StatusCode":200},"Body":{}}
                """.trim();
        when(mockConnection.sendAndReceive(anyString())).thenReturn(commandResponse);

        AtomicInteger count1 = new AtomicInteger(0);
        AtomicInteger count2 = new AtomicInteger(0);

        gateway.subscribe((id, state) -> count1.incrementAndGet());
        gateway.subscribe((id, state) -> count2.incrementAndGet());

        gateway.sendCommand("lutron-zone-1", LightState.switched(true)).join();

        assertThat(count1.get()).isEqualTo(1);
        assertThat(count2.get()).isEqualTo(1);
    }

    // --- Connection auto-connect on first call ---

    @Test
    void discoverDevices_autoConnectsWhenNotConnected() throws Exception {
        when(mockConnection.isConnected()).thenReturn(false);
        doNothing().when(mockConnection).connect();

        String zoneResponse = """
                {"CommuniqueType":"ReadResponse","Header":{"Url":"/zone","StatusCode":200},"Body":{"Zones":[]}}
                """.trim();
        String deviceResponse = """
                {"CommuniqueType":"ReadResponse","Header":{"Url":"/device","StatusCode":200},"Body":{"Devices":[]}}
                """.trim();

        when(mockConnection.sendAndReceive(contains("/zone")))
                .thenReturn(zoneResponse);
        when(mockConnection.sendAndReceive(contains("/device")))
                .thenReturn(deviceResponse);

        gateway.discoverDevices().join();

        verify(mockConnection).connect();
    }

    @Test
    void queryState_autoConnectsWhenNotConnected() throws Exception {
        // Populate device types cache
        populateDiscoveredDevices();

        String statusResponse = """
                {"CommuniqueType":"ReadResponse","Header":{"Url":"/zone/1/status","StatusCode":200},"Body":{"ZoneStatus":{"Zone":{"href":"/zone/1"},"Level":50}}}
                """.trim();

        reset(mockConnection);
        // First call returns false (not connected), then connect() is called, then it returns the response
        when(mockConnection.isConnected()).thenReturn(false);
        doNothing().when(mockConnection).connect();
        when(mockConnection.sendAndReceive(anyString())).thenReturn(statusResponse);

        gateway.queryState("lutron-zone-1").join();

        verify(mockConnection).connect();
    }

    @Test
    void sendCommand_autoConnectsWhenNotConnected() throws Exception {
        when(mockConnection.isConnected()).thenReturn(false);
        doNothing().when(mockConnection).connect();

        String commandResponse = """
                {"CommuniqueType":"CreateResponse","Header":{"Url":"/zone/1/commandprocessor","StatusCode":200},"Body":{}}
                """.trim();
        when(mockConnection.sendAndReceive(anyString())).thenReturn(commandResponse);

        gateway.sendCommand("lutron-zone-1", LightState.switched(true)).join();

        verify(mockConnection).connect();
    }

    @Test
    void discoverDevices_skipsConnectWhenAlreadyConnected() throws Exception {
        when(mockConnection.isConnected()).thenReturn(true);

        String zoneResponse = """
                {"CommuniqueType":"ReadResponse","Header":{"Url":"/zone","StatusCode":200},"Body":{"Zones":[]}}
                """.trim();
        String deviceResponse = """
                {"CommuniqueType":"ReadResponse","Header":{"Url":"/device","StatusCode":200},"Body":{"Devices":[]}}
                """.trim();

        when(mockConnection.sendAndReceive(contains("/zone")))
                .thenReturn(zoneResponse);
        when(mockConnection.sendAndReceive(contains("/device")))
                .thenReturn(deviceResponse);

        gateway.discoverDevices().join();

        verify(mockConnection, never()).connect();
    }

    @Test
    void discoverDevices_connectionFailure_throwsException() throws Exception {
        when(mockConnection.isConnected()).thenReturn(false);
        doThrow(new IOException("Connection refused")).when(mockConnection).connect();

        assertThatThrownBy(() -> gateway.discoverDevices().join())
                .isInstanceOf(CompletionException.class)
                .hasCauseInstanceOf(RuntimeException.class)
                .hasRootCauseInstanceOf(IOException.class);
    }

    @Test
    void discoverDevices_cachesDeviceTypes() throws Exception {
        populateDiscoveredDevices();

        // Now query state for zone 2 (shade) - should use cached type
        String statusResponse = """
                {"CommuniqueType":"ReadResponse","Header":{"Url":"/zone/2/status","StatusCode":200},"Body":{"ZoneStatus":{"Zone":{"href":"/zone/2"},"Level":40}}}
                """.trim();

        reset(mockConnection);
        when(mockConnection.isConnected()).thenReturn(true);
        when(mockConnection.sendAndReceive(anyString())).thenReturn(statusResponse);

        DeviceState state = gateway.queryState("lutron-zone-2").join();

        // Since zone 2 was "Shade" type during discovery, the state should be ShadeState
        assertThat(state).isInstanceOf(ShadeState.class);
        assertThat(((ShadeState) state).position()).isEqualTo(40);
    }

    // --- Helper to populate device types via discovery ---

    private void populateDiscoveredDevices() throws Exception {
        when(mockConnection.isConnected()).thenReturn(true);

        String zoneResponse = """
                {"CommuniqueType":"ReadResponse","Header":{"Url":"/zone","StatusCode":200},"Body":{"Zones":[{"href":"/zone/1","Name":"Living Room Dimmer","Category":{"Type":"Dimmed"}},{"href":"/zone/2","Name":"Bedroom Shade","Category":{"Type":"Shade"}},{"href":"/zone/3","Name":"Hallway Fan","Category":{"Type":"FanSpeed"}}]}}
                """.trim();

        String deviceResponse = """
                {"CommuniqueType":"ReadResponse","Header":{"Url":"/device","StatusCode":200},"Body":{"Devices":[]}}
                """.trim();

        when(mockConnection.sendAndReceive(contains("/zone")))
                .thenReturn(zoneResponse);
        when(mockConnection.sendAndReceive(contains("/device")))
                .thenReturn(deviceResponse);

        gateway.discoverDevices().join();
    }
}
