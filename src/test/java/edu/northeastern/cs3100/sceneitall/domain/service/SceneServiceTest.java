package edu.northeastern.cs3100.sceneitall.domain.service;

import edu.northeastern.cs3100.sceneitall.adapter.inmemory.InMemoryAreaRepository;
import edu.northeastern.cs3100.sceneitall.adapter.inmemory.InMemorySceneRepository;
import edu.northeastern.cs3100.sceneitall.domain.model.*;
import edu.northeastern.cs3100.sceneitall.domain.port.AreaRepository;
import edu.northeastern.cs3100.sceneitall.domain.port.DeviceGatewayPort;
import edu.northeastern.cs3100.sceneitall.domain.port.DeviceStateListener;
import edu.northeastern.cs3100.sceneitall.domain.port.SceneRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.*;

class SceneServiceTest {

    private SceneRepository sceneRepository;
    private AreaRepository areaRepository;
    private FakeDeviceGateway gateway;
    private SceneService service;

    @BeforeEach
    void setUp() {
        sceneRepository = new InMemorySceneRepository();
        areaRepository = new InMemoryAreaRepository();
        gateway = new FakeDeviceGateway();
        service = new SceneService(sceneRepository, areaRepository, gateway);
    }

    // ---- getAllScenes ----

    @Test
    void getAllScenes_returnsPrePopulatedScenes() {
        var scenes = service.getAllScenes();
        assertThat(scenes).isNotEmpty();
        assertThat(scenes).extracting(Scene::getName)
                .contains("Movie Night", "Good Morning", "Nighttime", "Focus Mode");
    }

    // ---- createScene ----

    @Test
    void createScene_savesNewScene() {
        var scene = new Scene("test-scene", "Test Scene");
        scene.addDeviceState(new DeviceTargetState("lr-light-1", LightState.switched(true)));

        Scene saved = service.createScene(scene);

        assertThat(saved.getId()).isEqualTo("test-scene");
        assertThat(service.getScene("test-scene")).isPresent();
    }

    @Test
    void createScene_rejectsDuplicateName() {
        var scene = new Scene("dup", "Movie Night");
        assertThatThrownBy(() -> service.createScene(scene))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void createScene_rejectsBlankName() {
        var scene = new Scene("blank", "   ");
        assertThatThrownBy(() -> service.createScene(scene))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("blank");
    }

    @Test
    void createScene_duplicateCheckIsCaseInsensitive() {
        var scene = new Scene("dup", "movie night");
        assertThatThrownBy(() -> service.createScene(scene))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ---- updateScene ----

    @Test
    void updateScene_updatesExistingScene() {
        var scene = service.getScene("movie-night").orElseThrow();
        scene.setName("Movie Night v2");

        Scene updated = service.updateScene(scene);

        assertThat(updated.getName()).isEqualTo("Movie Night v2");
        assertThat(service.getScene("movie-night").orElseThrow().getName())
                .isEqualTo("Movie Night v2");
    }

    @Test
    void updateScene_rejectsNonExistentScene() {
        var scene = new Scene("nonexistent", "Does Not Exist");
        assertThatThrownBy(() -> service.updateScene(scene))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void updateScene_allowsSameNameForSameScene() {
        var scene = service.getScene("movie-night").orElseThrow();
        // Updating with same name should not fail
        assertThatCode(() -> service.updateScene(scene)).doesNotThrowAnyException();
    }

    // ---- deleteScene ----

    @Test
    void deleteScene_removesScene() {
        service.deleteScene("movie-night");
        assertThat(service.getScene("movie-night")).isEmpty();
    }

    @Test
    void deleteScene_nonExistentDoesNotThrow() {
        assertThatCode(() -> service.deleteScene("nonexistent")).doesNotThrowAnyException();
    }

    // ---- activateScene ----

    @Test
    void activateScene_sendsCommandsForAllDevices() {
        service.activateScene("movie-night").join();

        // Movie Night has 6 device states
        assertThat(gateway.commandsSent).hasSize(6);
        assertThat(gateway.commandsSent).containsKeys(
                "lr-light-1", "lr-light-2", "lr-light-3", "lr-fan-1", "lr-shade-1", "lr-shade-2");
    }

    @Test
    void activateScene_sendsCorrectStates() {
        service.activateScene("movie-night").join();

        // lr-light-1 should be dimmed to 20
        assertThat(gateway.commandsSent.get("lr-light-1"))
                .isEqualTo(LightState.dimmable(true, 20));
        // lr-fan-1 should be off
        assertThat(gateway.commandsSent.get("lr-fan-1"))
                .isEqualTo(FanState.off());
        // lr-shade-1 should be closed
        assertThat(gateway.commandsSent.get("lr-shade-1"))
                .isEqualTo(ShadeState.closed());
    }

    @Test
    void activateScene_nonExistentFails() {
        var future = service.activateScene("nonexistent");
        assertThat(future).isCompletedExceptionally();
    }

    // ---- activateAreaScene ----

    @Test
    void activateAreaScene_withoutCascade_activatesOnlyTargetScene() {
        gateway.commandsSent.clear();

        var areaScene = new AreaScene("living-room", "movie-night", false);
        service.activateAreaScene(areaScene).join();

        // Only Movie Night's 6 devices
        assertThat(gateway.commandsSent).hasSize(6);
    }

    @Test
    void activateAreaScene_withCascade_activatesMatchingScenesInChildAreas() {
        // Create a scene named "Nighttime" in the living-room area
        var livingRoomNight = new Scene("lr-nighttime", "Nighttime");
        livingRoomNight.addDeviceState(new DeviceTargetState("lr-light-1", LightState.switched(false)));
        sceneRepository.saveScene(livingRoomNight);
        sceneRepository.saveAreaScene(new AreaScene("living-room", "lr-nighttime", false));

        gateway.commandsSent.clear();

        // Activate "Nighttime" from "home" with cascade
        var areaScene = new AreaScene("home", "nighttime", true);
        service.activateAreaScene(areaScene).join();

        // Should have activated the "nighttime" scene (7 devices) plus "lr-nighttime" (1 device)
        assertThat(gateway.commandsSent).containsKey("lr-light-1");
    }

    // ---- getScenesForArea ----

    @Test
    void getScenesForArea_returnsAssociatedScenes() {
        var scenes = service.getScenesForArea("living-room");
        assertThat(scenes).extracting(Scene::getName).contains("Movie Night");
    }

    @Test
    void getScenesForArea_returnsEmptyForUnassociatedArea() {
        var scenes = service.getScenesForArea("kitchen");
        assertThat(scenes).isEmpty();
    }

    // ---- saveAreaScene / deleteAreaScene ----

    @Test
    void saveAreaScene_createsAssociation() {
        service.saveAreaScene(new AreaScene("kitchen", "good-morning", false));

        var scenes = service.getScenesForArea("kitchen");
        assertThat(scenes).extracting(Scene::getName).contains("Good Morning");
    }

    @Test
    void deleteAreaScene_removesAssociation() {
        service.deleteAreaScene("living-room", "movie-night");

        var scenes = service.getScenesForArea("living-room");
        assertThat(scenes).extracting(Scene::getName).doesNotContain("Movie Night");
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
