package net.sceneitall.domain.port;

import net.sceneitall.domain.model.AreaScene;
import net.sceneitall.domain.model.Scene;

import java.util.List;
import java.util.Optional;

/**
 * Port for persisting and loading Scenes and AreaScenes.
 */
public interface SceneRepository {

    List<Scene> findAllScenes();

    Optional<Scene> findSceneById(String id);

    Scene saveScene(Scene scene);

    void deleteScene(String id);

    List<AreaScene> findAreaScenesByAreaId(String areaId);

    AreaScene saveAreaScene(AreaScene areaScene);

    void deleteAreaScene(String areaId, String sceneId);
}
