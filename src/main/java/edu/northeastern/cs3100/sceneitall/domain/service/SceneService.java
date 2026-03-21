package edu.northeastern.cs3100.sceneitall.domain.service;

import edu.northeastern.cs3100.sceneitall.domain.model.AreaScene;
import edu.northeastern.cs3100.sceneitall.domain.model.Scene;
import edu.northeastern.cs3100.sceneitall.domain.port.AreaRepository;
import edu.northeastern.cs3100.sceneitall.domain.port.DeviceGatewayPort;
import edu.northeastern.cs3100.sceneitall.domain.port.SceneRepository;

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

    public Scene createScene(Scene scene) {
        throw new UnsupportedOperationException("TODO: implement in agent phase");
    }

    public Scene updateScene(Scene scene) {
        throw new UnsupportedOperationException("TODO: implement in agent phase");
    }

    public void deleteScene(String id) {
        throw new UnsupportedOperationException("TODO: implement in agent phase");
    }

    public CompletableFuture<Void> activateScene(String sceneId) {
        throw new UnsupportedOperationException("TODO: implement in agent phase");
    }

    public CompletableFuture<Void> activateAreaScene(AreaScene areaScene) {
        throw new UnsupportedOperationException("TODO: implement in agent phase");
    }

    public List<Scene> getScenesForArea(String areaId) {
        throw new UnsupportedOperationException("TODO: implement in agent phase");
    }
}
