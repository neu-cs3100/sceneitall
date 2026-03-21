package edu.northeastern.cs3100.sceneitall.ui.viewmodel;

import edu.northeastern.cs3100.sceneitall.domain.model.AreaScene;
import edu.northeastern.cs3100.sceneitall.domain.model.Scene;
import edu.northeastern.cs3100.sceneitall.domain.service.AreaService;
import edu.northeastern.cs3100.sceneitall.domain.service.SceneService;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.List;
import java.util.function.Consumer;

/**
 * ViewModel for the scene list view.
 * Exposes an observable list of scene summary items and commands for CRUD operations.
 */
public class SceneListViewModel {

    /**
     * A summary row representing one scene in the list.
     */
    public static class SceneItem {
        private final StringProperty id = new SimpleStringProperty();
        private final StringProperty name = new SimpleStringProperty();
        private final StringProperty deviceCount = new SimpleStringProperty();
        private final StringProperty areaName = new SimpleStringProperty();
        private final BooleanProperty activating = new SimpleBooleanProperty(false);

        public SceneItem(String id, String name, int deviceCount, String areaName) {
            this.id.set(id);
            this.name.set(name);
            this.deviceCount.set(String.valueOf(deviceCount));
            this.areaName.set(areaName != null ? areaName : "Unassigned");
        }

        public StringProperty idProperty() { return id; }
        public StringProperty nameProperty() { return name; }
        public StringProperty deviceCountProperty() { return deviceCount; }
        public StringProperty areaNameProperty() { return areaName; }
        public BooleanProperty activatingProperty() { return activating; }

        public String getId() { return id.get(); }
        public String getName() { return name.get(); }
    }

    private final SceneService sceneService;
    private final AreaService areaService;
    private final ObservableList<SceneItem> scenes = FXCollections.observableArrayList();
    private final StringProperty statusMessage = new SimpleStringProperty("");
    private final BooleanProperty loading = new SimpleBooleanProperty(false);

    // Callbacks for navigation
    private Consumer<String> onEditScene;
    private Runnable onNewScene;

    public SceneListViewModel(SceneService sceneService, AreaService areaService) {
        this.sceneService = sceneService;
        this.areaService = areaService;
    }

    public ObservableList<SceneItem> getScenes() { return scenes; }
    public StringProperty statusMessageProperty() { return statusMessage; }
    public BooleanProperty loadingProperty() { return loading; }

    public void setOnEditScene(Consumer<String> onEditScene) {
        this.onEditScene = onEditScene;
    }

    public void setOnNewScene(Runnable onNewScene) {
        this.onNewScene = onNewScene;
    }

    /**
     * Loads all scenes from the service and populates the observable list.
     */
    public void loadScenes() {
        loading.set(true);
        scenes.clear();

        try {
            List<Scene> allScenes = sceneService.getAllScenes();
            for (Scene scene : allScenes) {
                String areaName = findAreaNameForScene(scene.getId());
                scenes.add(new SceneItem(
                        scene.getId(),
                        scene.getName(),
                        scene.getDeviceStates().size(),
                        areaName
                ));
            }
            statusMessage.set("Loaded %d scenes".formatted(scenes.size()));
        } catch (Exception e) {
            statusMessage.set("Error loading scenes: " + e.getMessage());
        } finally {
            loading.set(false);
        }
    }

    /**
     * Activates a scene by ID, sending commands to all its devices.
     */
    public void activateScene(String sceneId) {
        SceneItem item = scenes.stream()
                .filter(s -> s.getId().equals(sceneId))
                .findFirst()
                .orElse(null);

        if (item != null) {
            item.activatingProperty().set(true);
        }

        sceneService.activateScene(sceneId).whenComplete((v, ex) -> {
            if (item != null) {
                item.activatingProperty().set(false);
            }
            if (ex != null) {
                statusMessage.set("Failed to activate scene: " + ex.getMessage());
            } else {
                statusMessage.set("Scene activated successfully");
            }
        });
    }

    /**
     * Deletes a scene by ID and refreshes the list.
     */
    public void deleteScene(String sceneId) {
        try {
            sceneService.deleteScene(sceneId);
            loadScenes();
            statusMessage.set("Scene deleted");
        } catch (Exception e) {
            statusMessage.set("Error deleting scene: " + e.getMessage());
        }
    }

    /**
     * Triggers navigation to the scene builder in edit mode.
     */
    public void editScene(String sceneId) {
        if (onEditScene != null) {
            onEditScene.accept(sceneId);
        }
    }

    /**
     * Triggers navigation to the scene builder in create mode.
     */
    public void newScene() {
        if (onNewScene != null) {
            onNewScene.run();
        }
    }

    /**
     * Finds the area name for a scene by checking AreaScene associations across all areas.
     */
    private String findAreaNameForScene(String sceneId) {
        for (var area : areaService.getAllAreas()) {
            List<AreaScene> areaScenes = sceneService.getAreaScenesForArea(area.getId());
            for (AreaScene as : areaScenes) {
                if (as.sceneId().equals(sceneId)) {
                    return area.getName();
                }
            }
        }
        return null;
    }
}
