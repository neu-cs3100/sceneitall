package edu.northeastern.cs3100.sceneitall.domain.service;

import edu.northeastern.cs3100.sceneitall.domain.model.Area;
import edu.northeastern.cs3100.sceneitall.domain.model.AreaScene;
import edu.northeastern.cs3100.sceneitall.domain.model.DeviceTargetState;
import edu.northeastern.cs3100.sceneitall.domain.model.Scene;
import edu.northeastern.cs3100.sceneitall.domain.port.AreaRepository;
import edu.northeastern.cs3100.sceneitall.domain.port.DeviceGatewayPort;
import edu.northeastern.cs3100.sceneitall.domain.port.SceneRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Service for scene CRUD and activation.
 */
public class SceneService {

    private final SceneRepository sceneRepository;
    private final AreaRepository areaRepository;
    private final DeviceGatewayPort gateway;

    public SceneService(SceneRepository sceneRepository, AreaRepository areaRepository,
                        DeviceGatewayPort gateway) {
        this.sceneRepository = sceneRepository;
        this.areaRepository = areaRepository;
        this.gateway = gateway;
    }

    public List<Scene> getAllScenes() {
        return sceneRepository.findAllScenes();
    }

    public Optional<Scene> getScene(String id) {
        return sceneRepository.findSceneById(id);
    }

    /**
     * Creates a new scene after validating name uniqueness.
     *
     * @throws IllegalArgumentException if the scene name is blank or already taken
     */
    public Scene createScene(Scene scene) {
        validateSceneName(scene.getName(), scene.getId());
        return sceneRepository.saveScene(scene);
    }

    /**
     * Updates an existing scene.
     *
     * @throws IllegalArgumentException if the scene name is blank or duplicates another scene
     * @throws java.util.NoSuchElementException if the scene does not exist
     */
    public Scene updateScene(Scene scene) {
        sceneRepository.findSceneById(scene.getId())
                .orElseThrow(() -> new java.util.NoSuchElementException(
                        "Scene not found: " + scene.getId()));
        validateSceneName(scene.getName(), scene.getId());
        return sceneRepository.saveScene(scene);
    }

    /**
     * Deletes a scene by ID. Also removes any AreaScene associations.
     */
    public void deleteScene(String id) {
        sceneRepository.deleteScene(id);
    }

    /**
     * Activates a scene by sending commands for each device target state via the gateway.
     * All commands are sent concurrently and the returned future completes when all finish.
     */
    public CompletableFuture<Void> activateScene(String sceneId) {
        Optional<Scene> sceneOpt = sceneRepository.findSceneById(sceneId);
        if (sceneOpt.isEmpty()) {
            return CompletableFuture.failedFuture(
                    new java.util.NoSuchElementException("Scene not found: " + sceneId));
        }

        Scene scene = sceneOpt.get();
        List<CompletableFuture<Void>> futures = scene.getDeviceStates().stream()
                .map(dts -> gateway.sendCommand(dts.deviceId(), dts.targetState()))
                .toList();

        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
    }

    /**
     * Activates a scene within an area context. If cascade is true, also finds and
     * activates scenes with the same name in child areas (recursively).
     */
    public CompletableFuture<Void> activateAreaScene(AreaScene areaScene) {
        // First, activate the scene itself
        CompletableFuture<Void> activatePrimary = activateScene(areaScene.sceneId());

        if (!areaScene.cascade()) {
            return activatePrimary;
        }

        // Get the scene name to match in child areas
        Optional<Scene> primarySceneOpt = sceneRepository.findSceneById(areaScene.sceneId());
        if (primarySceneOpt.isEmpty()) {
            return activatePrimary; // will already fail
        }
        String sceneName = primarySceneOpt.get().getName();

        // Find all child area IDs recursively
        List<String> childAreaIds = new ArrayList<>();
        collectChildAreaIds(areaScene.areaId(), childAreaIds);

        // For each child area, find scenes with the same name and activate them
        List<CompletableFuture<Void>> cascadeFutures = new ArrayList<>();
        cascadeFutures.add(activatePrimary);

        for (String childAreaId : childAreaIds) {
            List<AreaScene> childAreaScenes = sceneRepository.findAreaScenesByAreaId(childAreaId);
            for (AreaScene childAs : childAreaScenes) {
                sceneRepository.findSceneById(childAs.sceneId())
                        .filter(s -> s.getName().equals(sceneName))
                        .ifPresent(s -> cascadeFutures.add(activateScene(s.getId())));
            }
        }

        return CompletableFuture.allOf(cascadeFutures.toArray(CompletableFuture[]::new));
    }

    /**
     * Returns all scenes associated with a given area via AreaScene mappings.
     */
    public List<Scene> getScenesForArea(String areaId) {
        List<AreaScene> areaScenes = sceneRepository.findAreaScenesByAreaId(areaId);
        return areaScenes.stream()
                .map(as -> sceneRepository.findSceneById(as.sceneId()))
                .flatMap(Optional::stream)
                .toList();
    }

    /**
     * Saves or updates an area-scene association.
     */
    public AreaScene saveAreaScene(AreaScene areaScene) {
        return sceneRepository.saveAreaScene(areaScene);
    }

    /**
     * Removes an area-scene association.
     */
    public void deleteAreaScene(String areaId, String sceneId) {
        sceneRepository.deleteAreaScene(areaId, sceneId);
    }

    /**
     * Returns all area-scene associations for a given area.
     */
    public List<AreaScene> getAreaScenesForArea(String areaId) {
        return sceneRepository.findAreaScenesByAreaId(areaId);
    }

    // ---- private helpers ----

    private void validateSceneName(String name, String excludeId) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Scene name must not be blank");
        }
        boolean duplicate = sceneRepository.findAllScenes().stream()
                .anyMatch(s -> s.getName().equalsIgnoreCase(name) && !s.getId().equals(excludeId));
        if (duplicate) {
            throw new IllegalArgumentException("A scene named '%s' already exists".formatted(name));
        }
    }

    private void collectChildAreaIds(String parentId, List<String> result) {
        Optional<Area> areaOpt = areaRepository.findById(parentId);
        if (areaOpt.isEmpty()) return;

        Area area = areaOpt.get();
        for (String childId : area.getChildAreaIds()) {
            result.add(childId);
            collectChildAreaIds(childId, result);
        }
    }
}
