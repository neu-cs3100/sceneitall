package edu.northeastern.cs3100.sceneitall.ui.viewmodel;

import edu.northeastern.cs3100.sceneitall.adapter.inmemory.InMemoryAreaRepository;
import edu.northeastern.cs3100.sceneitall.adapter.inmemory.InMemorySceneRepository;
import edu.northeastern.cs3100.sceneitall.domain.model.*;
import edu.northeastern.cs3100.sceneitall.domain.port.DeviceGatewayPort;
import edu.northeastern.cs3100.sceneitall.domain.port.DeviceStateListener;
import edu.northeastern.cs3100.sceneitall.domain.service.AreaService;
import edu.northeastern.cs3100.sceneitall.domain.service.SceneService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.*;

class SceneListViewModelTest {

    private InMemorySceneRepository sceneRepo;
    private InMemoryAreaRepository areaRepo;
    private FakeDeviceGateway gateway;
    private SceneService sceneService;
    private AreaService areaService;
    private SceneListViewModel vm;

    @BeforeEach
    void setUp() {
        sceneRepo = new InMemorySceneRepository();
        areaRepo = new InMemoryAreaRepository();
        gateway = new FakeDeviceGateway();
        sceneService = new SceneService(sceneRepo, areaRepo, gateway);
        areaService = new AreaService(areaRepo);
        vm = new SceneListViewModel(sceneService, areaService);
    }

    // ---- loadScenes ----

    @Test
    void loadScenes_populatesSceneList() {
        vm.loadScenes();
        assertThat(vm.getScenes()).isNotEmpty();
        assertThat(vm.getScenes()).hasSizeGreaterThanOrEqualTo(4);
    }

    @Test
    void loadScenes_sceneItemsHaveCorrectNames() {
        vm.loadScenes();
        assertThat(vm.getScenes()).extracting(SceneListViewModel.SceneItem::getName)
                .contains("Movie Night", "Good Morning", "Nighttime", "Focus Mode");
    }

    @Test
    void loadScenes_setsStatusMessage() {
        vm.loadScenes();
        assertThat(vm.statusMessageProperty().get()).contains("Loaded");
    }

    @Test
    void loadScenes_setsLoadingToFalseAfterCompletion() {
        vm.loadScenes();
        assertThat(vm.loadingProperty().get()).isFalse();
    }

    @Test
    void loadScenes_includesDeviceCount() {
        vm.loadScenes();
        var movieNight = vm.getScenes().stream()
                .filter(s -> s.getName().equals("Movie Night"))
                .findFirst()
                .orElseThrow();
        // Movie Night has 6 device states
        assertThat(movieNight.deviceCountProperty().get()).isEqualTo("6");
    }

    @Test
    void loadScenes_includesAreaNameForAssignedScene() {
        vm.loadScenes();
        var movieNight = vm.getScenes().stream()
                .filter(s -> s.getName().equals("Movie Night"))
                .findFirst()
                .orElseThrow();
        // Movie Night is assigned to Living Room
        assertThat(movieNight.areaNameProperty().get()).isEqualTo("Living Room");
    }

    @Test
    void loadScenes_unassignedSceneShowsUnassigned() {
        vm.loadScenes();
        var goodMorning = vm.getScenes().stream()
                .filter(s -> s.getName().equals("Good Morning"))
                .findFirst()
                .orElseThrow();
        assertThat(goodMorning.areaNameProperty().get()).isEqualTo("Unassigned");
    }

    // ---- deleteScene ----

    @Test
    void deleteScene_removesFromList() {
        vm.loadScenes();
        int sizeBefore = vm.getScenes().size();

        vm.deleteScene("movie-night");

        assertThat(vm.getScenes()).hasSize(sizeBefore - 1);
        assertThat(vm.getScenes()).extracting(SceneListViewModel.SceneItem::getName)
                .doesNotContain("Movie Night");
    }

    // ---- activateScene ----

    @Test
    void activateScene_sendsCommands() {
        vm.loadScenes();
        vm.activateScene("movie-night");

        assertThat(gateway.commandsSent).isNotEmpty();
    }

    @Test
    void activateScene_setsStatusOnSuccess() {
        vm.loadScenes();
        vm.activateScene("movie-night");

        assertThat(vm.statusMessageProperty().get()).contains("activated");
    }

    // ---- Navigation callbacks ----

    @Test
    void editScene_invokesCallback() {
        String[] editedId = {null};
        vm.setOnEditScene(id -> editedId[0] = id);

        vm.editScene("movie-night");

        assertThat(editedId[0]).isEqualTo("movie-night");
    }

    @Test
    void newScene_invokesCallback() {
        boolean[] called = {false};
        vm.setOnNewScene(() -> called[0] = true);

        vm.newScene();

        assertThat(called[0]).isTrue();
    }

    // ---- Fake gateway ----

    private static class FakeDeviceGateway implements DeviceGatewayPort {
        final Map<String, DeviceState> commandsSent = new LinkedHashMap<>();

        @Override
        public CompletableFuture<List<Device>> discoverDevices() {
            return CompletableFuture.completedFuture(List.of());
        }

        @Override
        public CompletableFuture<DeviceState> queryState(String deviceId) {
            return CompletableFuture.completedFuture(LightState.switched(false));
        }

        @Override
        public CompletableFuture<Void> sendCommand(String deviceId, DeviceState targetState) {
            commandsSent.put(deviceId, targetState);
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public void subscribe(DeviceStateListener listener) { }

        @Override
        public void unsubscribe(DeviceStateListener listener) { }
    }
}
