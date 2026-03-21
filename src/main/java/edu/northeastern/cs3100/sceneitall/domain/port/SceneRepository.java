package edu.northeastern.cs3100.sceneitall.domain.port;

import edu.northeastern.cs3100.sceneitall.domain.model.AreaScene;
import edu.northeastern.cs3100.sceneitall.domain.model.Scene;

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
