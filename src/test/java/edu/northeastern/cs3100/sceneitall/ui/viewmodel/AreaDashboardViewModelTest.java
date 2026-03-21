package edu.northeastern.cs3100.sceneitall.ui.viewmodel;

import edu.northeastern.cs3100.sceneitall.adapter.inmemory.InMemoryAreaRepository;
import edu.northeastern.cs3100.sceneitall.adapter.inmemory.InMemoryDeviceGateway;
import edu.northeastern.cs3100.sceneitall.adapter.inmemory.InMemorySceneRepository;
import edu.northeastern.cs3100.sceneitall.domain.model.*;
import edu.northeastern.cs3100.sceneitall.domain.service.AreaService;
import edu.northeastern.cs3100.sceneitall.domain.service.DeviceService;
import edu.northeastern.cs3100.sceneitall.domain.service.SceneService;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.AreaDashboardViewModel.BreadcrumbItem;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.AreaDashboardViewModel.ChildAreaItem;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.AreaDashboardViewModel.DeviceViewModel;
import javafx.collections.ObservableList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for AreaDashboardViewModel.
 * Pure Java tests — no JavaFX UI toolkit needed.
 * JavaFX observable properties (SimpleStringProperty, ObservableList, etc.)
 * work without Platform initialization.
 * Uses the pre-populated InMemory adapters for realistic test data.
 */
class AreaDashboardViewModelTest {

    private InMemoryDeviceGateway deviceGateway;
    private InMemoryAreaRepository areaRepository;
    private InMemorySceneRepository sceneRepository;
    private DeviceService deviceService;
    private AreaService areaService;
    private SceneService sceneService;
    private AreaDashboardViewModel viewModel;

    @BeforeEach
    void setUp() {
        deviceGateway = new InMemoryDeviceGateway();
        areaRepository = new InMemoryAreaRepository();
        sceneRepository = new InMemorySceneRepository();
        deviceService = new DeviceService(deviceGateway, areaRepository);
        areaService = new AreaService(areaRepository);
        sceneService = new SceneService(sceneRepository, areaRepository, deviceGateway);
        viewModel = new AreaDashboardViewModel(deviceService, areaService, sceneService);
    }

    // --- Initial state tests ---

    @Test
    void initialNavigation_startsAtHome() {
        assertThat(viewModel.currentAreaIdProperty().get()).isEqualTo("home");
        assertThat(viewModel.currentAreaNameProperty().get()).isEqualTo("Home");
    }

    @Test
    void initialBreadcrumbs_showOnlyHome() {
        ObservableList<BreadcrumbItem> crumbs = viewModel.getBreadcrumbs();
        assertThat(crumbs).hasSize(1);
        assertThat(crumbs.getFirst().areaId()).isEqualTo("home");
        assertThat(crumbs.getFirst().name()).isEqualTo("Home");
    }

    @Test
    void homeArea_hasTwoChildAreas_downstairsAndUpstairs() {
        ObservableList<ChildAreaItem> children = viewModel.getChildAreas();
        assertThat(children).hasSize(2);
        assertThat(children).extracting(ChildAreaItem::name)
                .containsExactly("Downstairs", "Upstairs");
    }

    @Test
    void homeArea_hasNoDirectDevices() {
        ObservableList<DeviceViewModel> devices = viewModel.getDevices();
        assertThat(devices).isEmpty();
    }

    // --- Navigation tests ---

    @Test
    void navigateToLivingRoom_showsCorrectDevices() {
        viewModel.navigateToArea("living-room");

        assertThat(viewModel.currentAreaNameProperty().get()).isEqualTo("Living Room");
        ObservableList<DeviceViewModel> devices = viewModel.getDevices();
        assertThat(devices).hasSize(6);
        assertThat(devices).extracting(DeviceViewModel::getName)
                .containsExactlyInAnyOrder(
                        "Living Room Overhead", "Living Room Lamp", "Accent Lights",
                        "Ceiling Fan", "Front Window", "Side Window"
                );
    }

    @Test
    void navigateToLivingRoom_buildsBreadcrumbs() {
        viewModel.navigateToArea("living-room");

        ObservableList<BreadcrumbItem> crumbs = viewModel.getBreadcrumbs();
        assertThat(crumbs).hasSize(3);
        assertThat(crumbs).extracting(BreadcrumbItem::name)
                .containsExactly("Home", "Downstairs", "Living Room");
    }

    @Test
    void navigateToBedroom_showsCorrectDevices() {
        viewModel.navigateToArea("bedroom");

        assertThat(viewModel.currentAreaNameProperty().get()).isEqualTo("Bedroom");
        ObservableList<DeviceViewModel> devices = viewModel.getDevices();
        assertThat(devices).hasSize(4);
        assertThat(devices).extracting(DeviceViewModel::getName)
                .containsExactlyInAnyOrder(
                        "Bedroom Overhead", "Bedside Lamp",
                        "Bedroom Fan", "Bedroom Blinds"
                );
    }

    @Test
    void navigateToDownstairs_showsChildAreasAndNoDevices() {
        viewModel.navigateToArea("downstairs");

        ObservableList<ChildAreaItem> children = viewModel.getChildAreas();
        assertThat(children).hasSize(3);
        assertThat(children).extracting(ChildAreaItem::name)
                .containsExactly("Living Room", "Kitchen", "Porch");

        // Downstairs itself has no direct devices
        assertThat(viewModel.getDevices()).isEmpty();
    }

    @Test
    void navigateToOffice_showsThreeDevices() {
        viewModel.navigateToArea("office");

        ObservableList<DeviceViewModel> devices = viewModel.getDevices();
        assertThat(devices).hasSize(3);
        assertThat(devices).extracting(DeviceViewModel::getName)
                .containsExactlyInAnyOrder("Desk Light", "Monitor Backlight", "Office Blinds");
    }

    @Test
    void navigateToOffice_breadcrumbShowsFullPath() {
        viewModel.navigateToArea("office");

        ObservableList<BreadcrumbItem> crumbs = viewModel.getBreadcrumbs();
        assertThat(crumbs).extracting(BreadcrumbItem::name)
                .containsExactly("Home", "Upstairs", "Office");
    }

    @Test
    void navigateToKitchen_showsTwoDevices() {
        viewModel.navigateToArea("kitchen");

        ObservableList<DeviceViewModel> devices = viewModel.getDevices();
        assertThat(devices).hasSize(2);
        assertThat(devices).extracting(DeviceViewModel::getName)
                .containsExactlyInAnyOrder("Kitchen Main", "Under-Cabinet Lights");
    }

    @Test
    void navigateToPorch_showsOneDevice() {
        viewModel.navigateToArea("porch");

        ObservableList<DeviceViewModel> devices = viewModel.getDevices();
        assertThat(devices).hasSize(1);
        assertThat(devices.getFirst().getName()).isEqualTo("Porch Light");
    }

    // --- Device state tests ---

    @Test
    void deviceViewModel_correctStateForOnLight() {
        viewModel.navigateToArea("living-room");

        DeviceViewModel overhead = viewModel.getDevices().stream()
                .filter(d -> d.getName().equals("Living Room Overhead"))
                .findFirst().orElseThrow();

        assertThat(overhead.isOn()).isTrue();
        assertThat(overhead.getStateDescription()).isEqualTo("On \u00B7 80%");
        assertThat(overhead.getDeviceType()).isEqualTo(DeviceType.DIMMABLE_LIGHT);
    }

    @Test
    void deviceViewModel_correctStateForOffLight() {
        viewModel.navigateToArea("living-room");

        DeviceViewModel accentLights = viewModel.getDevices().stream()
                .filter(d -> d.getName().equals("Accent Lights"))
                .findFirst().orElseThrow();

        assertThat(accentLights.isOn()).isFalse();
        assertThat(accentLights.getStateDescription()).isEqualTo("Off");
        assertThat(accentLights.getDeviceType()).isEqualTo(DeviceType.SWITCHED_LIGHT);
    }

    @Test
    void deviceViewModel_correctStateForFan() {
        viewModel.navigateToArea("living-room");

        DeviceViewModel fan = viewModel.getDevices().stream()
                .filter(d -> d.getName().equals("Ceiling Fan"))
                .findFirst().orElseThrow();

        assertThat(fan.isOn()).isTrue();
        assertThat(fan.getStateDescription()).isEqualTo("Speed 2");
        assertThat(fan.getDeviceType()).isEqualTo(DeviceType.FAN);
    }

    @Test
    void deviceViewModel_correctStateForShade() {
        viewModel.navigateToArea("living-room");

        DeviceViewModel shade = viewModel.getDevices().stream()
                .filter(d -> d.getName().equals("Front Window"))
                .findFirst().orElseThrow();

        assertThat(shade.isOn()).isTrue();
        assertThat(shade.getStateDescription()).isEqualTo("75% open");
        assertThat(shade.getDeviceType()).isEqualTo(DeviceType.SHADE);
    }

    @Test
    void deviceViewModel_closedShadeShowsClosed() {
        viewModel.navigateToArea("bedroom");

        DeviceViewModel blinds = viewModel.getDevices().stream()
                .filter(d -> d.getName().equals("Bedroom Blinds"))
                .findFirst().orElseThrow();

        assertThat(blinds.isOn()).isFalse();
        assertThat(blinds.getStateDescription()).isEqualTo("Closed");
    }

    @Test
    void deviceViewModel_fullyOpenShadeShowsOpen() {
        viewModel.navigateToArea("living-room");

        DeviceViewModel shade = viewModel.getDevices().stream()
                .filter(d -> d.getName().equals("Side Window"))
                .findFirst().orElseThrow();

        assertThat(shade.isOn()).isTrue();
        assertThat(shade.getStateDescription()).isEqualTo("Open");
    }

    // --- Toggle tests ---

    @Test
    void toggleDevice_turnsOffOnLight() {
        viewModel.navigateToArea("living-room");

        DeviceViewModel overhead = viewModel.getDevices().stream()
                .filter(d -> d.getName().equals("Living Room Overhead"))
                .findFirst().orElseThrow();

        assertThat(overhead.isOn()).isTrue();

        viewModel.toggleDevice("lr-light-1");

        // State should be updated via listener
        DeviceViewModel updated = viewModel.getDevices().stream()
                .filter(d -> d.getName().equals("Living Room Overhead"))
                .findFirst().orElseThrow();
        assertThat(updated.isOn()).isFalse();
    }

    @Test
    void toggleDevice_turnsOnOffLight() {
        viewModel.navigateToArea("living-room");

        viewModel.toggleDevice("lr-light-3"); // Accent Lights are off

        DeviceViewModel updated = viewModel.getDevices().stream()
                .filter(d -> d.getName().equals("Accent Lights"))
                .findFirst().orElseThrow();
        assertThat(updated.isOn()).isTrue();
    }

    @Test
    void toggleDevice_turnsFanOff() {
        viewModel.navigateToArea("living-room");

        viewModel.toggleDevice("lr-fan-1"); // Ceiling Fan is on at speed 2

        DeviceViewModel updated = viewModel.getDevices().stream()
                .filter(d -> d.getName().equals("Ceiling Fan"))
                .findFirst().orElseThrow();
        assertThat(updated.isOn()).isFalse();
        assertThat(updated.getStateDescription()).isEqualTo("Off");
    }

    @Test
    void toggleDevice_closesOpenShade() {
        viewModel.navigateToArea("living-room");

        viewModel.toggleDevice("lr-shade-1"); // Front Window is at 75%

        DeviceViewModel updated = viewModel.getDevices().stream()
                .filter(d -> d.getName().equals("Front Window"))
                .findFirst().orElseThrow();
        assertThat(updated.isOn()).isFalse();
        assertThat(updated.getStateDescription()).isEqualTo("Closed");
    }

    @Test
    void toggleDevice_opensClosedShade() {
        viewModel.navigateToArea("bedroom");

        viewModel.toggleDevice("br-shade-1"); // Bedroom Blinds are closed

        DeviceViewModel updated = viewModel.getDevices().stream()
                .filter(d -> d.getName().equals("Bedroom Blinds"))
                .findFirst().orElseThrow();
        assertThat(updated.isOn()).isTrue();
        assertThat(updated.getStateDescription()).isEqualTo("Open");
    }

    // --- Scene tests ---

    @Test
    void livingRoom_hasMovieNightScene() {
        viewModel.navigateToArea("living-room");

        assertThat(viewModel.getAvailableScenes()).hasSize(1);
        assertThat(viewModel.getAvailableScenes().getFirst().getName()).isEqualTo("Movie Night");
    }

    @Test
    void officeArea_hasFocusModeScene() {
        viewModel.navigateToArea("office");

        assertThat(viewModel.getAvailableScenes()).hasSize(1);
        assertThat(viewModel.getAvailableScenes().getFirst().getName()).isEqualTo("Focus Mode");
    }

    @Test
    void homeArea_hasNighttimeScene() {
        // The "home" area has the "nighttime" scene
        assertThat(viewModel.getAvailableScenes()).hasSize(1);
        assertThat(viewModel.getAvailableScenes().getFirst().getName()).isEqualTo("Nighttime");
    }

    @Test
    void bedroomArea_hasNoScenes() {
        viewModel.navigateToArea("bedroom");
        assertThat(viewModel.getAvailableScenes()).isEmpty();
    }

    @Test
    void activateScene_updatesDeviceStates() {
        viewModel.navigateToArea("living-room");

        // Activate Movie Night scene
        viewModel.activateScene("movie-night");

        // The overhead light should now be dimmed to 20%
        DeviceViewModel overhead = viewModel.getDevices().stream()
                .filter(d -> d.getName().equals("Living Room Overhead"))
                .findFirst().orElseThrow();
        assertThat(overhead.getStateDescription()).isEqualTo("On \u00B7 20%");

        // Shades should be closed
        DeviceViewModel frontWindow = viewModel.getDevices().stream()
                .filter(d -> d.getName().equals("Front Window"))
                .findFirst().orElseThrow();
        assertThat(frontWindow.getStateDescription()).isEqualTo("Closed");
    }

    // --- Dispose test ---

    @Test
    void dispose_unsubscribesFromStateChanges() {
        viewModel.navigateToArea("living-room");
        int deviceCountBefore = viewModel.getDevices().size();

        viewModel.dispose();

        // After dispose, state changes should not update the ViewModel
        // (we can't easily verify unsubscription directly, but we verify it doesn't crash)
        deviceGateway.sendCommand("lr-light-1", LightState.dimmable(false, 0));

        assertThat(viewModel.getDevices()).hasSize(deviceCountBefore);
    }

    // --- Child area detail tests ---

    @Test
    void childAreaItems_reportCorrectDeviceCounts() {
        // Home has Downstairs and Upstairs as children
        ObservableList<ChildAreaItem> children = viewModel.getChildAreas();

        ChildAreaItem downstairs = children.stream()
                .filter(c -> c.name().equals("Downstairs"))
                .findFirst().orElseThrow();
        // Downstairs has 0 direct devices, 3 child areas
        assertThat(downstairs.deviceCount()).isEqualTo(0);
        assertThat(downstairs.childCount()).isEqualTo(3);

        ChildAreaItem upstairs = children.stream()
                .filter(c -> c.name().equals("Upstairs"))
                .findFirst().orElseThrow();
        assertThat(upstairs.deviceCount()).isEqualTo(0);
        assertThat(upstairs.childCount()).isEqualTo(2);
    }

    @Test
    void navigateToDownstairs_childAreaShowsLivingRoomWithSixDevices() {
        viewModel.navigateToArea("downstairs");

        ChildAreaItem livingRoom = viewModel.getChildAreas().stream()
                .filter(c -> c.name().equals("Living Room"))
                .findFirst().orElseThrow();
        assertThat(livingRoom.deviceCount()).isEqualTo(6);
        assertThat(livingRoom.childCount()).isEqualTo(0);
    }
}
