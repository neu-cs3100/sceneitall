package edu.northeastern.cs3100.sceneitall.ui.viewmodel;

import edu.northeastern.cs3100.sceneitall.domain.model.*;
import edu.northeastern.cs3100.sceneitall.domain.service.AreaService;
import edu.northeastern.cs3100.sceneitall.domain.service.DeviceService;
import edu.northeastern.cs3100.sceneitall.domain.service.SceneService;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * ViewModel for the multi-step scene builder wizard.
 * Steps: 0=Name, 1=Select Devices, 2=Configure States, 3=Assign Area, 4=Review & Save
 */
public class SceneBuilderViewModel {

    public enum WizardStep {
        NAME_SCENE(0, "Name Scene"),
        SELECT_DEVICES(1, "Select Devices"),
        CONFIGURE_STATES(2, "Configure States"),
        ASSIGN_AREA(3, "Assign to Area"),
        REVIEW_SAVE(4, "Review & Save");

        private final int index;
        private final String label;

        WizardStep(int index, String label) {
            this.index = index;
            this.label = label;
        }

        public int getIndex() { return index; }
        public String getLabel() { return label; }

        public static WizardStep fromIndex(int index) {
            return Arrays.stream(values())
                    .filter(s -> s.index == index)
                    .findFirst()
                    .orElseThrow();
        }
    }

    /**
     * Represents a device available for selection, grouped by area.
     */
    public static class DeviceSelectionItem {
        private final StringProperty deviceId = new SimpleStringProperty();
        private final StringProperty deviceName = new SimpleStringProperty();
        private final StringProperty areaName = new SimpleStringProperty();
        private final ObjectProperty<DeviceType> deviceType = new SimpleObjectProperty<>();
        private final BooleanProperty selected = new SimpleBooleanProperty(false);

        public DeviceSelectionItem(String deviceId, String deviceName, String areaName, DeviceType type) {
            this.deviceId.set(deviceId);
            this.deviceName.set(deviceName);
            this.areaName.set(areaName);
            this.deviceType.set(type);
        }

        public StringProperty deviceIdProperty() { return deviceId; }
        public StringProperty deviceNameProperty() { return deviceName; }
        public StringProperty areaNameProperty() { return areaName; }
        public ObjectProperty<DeviceType> deviceTypeProperty() { return deviceType; }
        public BooleanProperty selectedProperty() { return selected; }

        public String getDeviceId() { return deviceId.get(); }
        public String getDeviceName() { return deviceName.get(); }
        public String getAreaName() { return areaName.get(); }
        public DeviceType getDeviceType() { return deviceType.get(); }
        public boolean isSelected() { return selected.get(); }
    }

    /**
     * Holds the target state configuration for a selected device.
     */
    public static class DeviceConfigItem {
        private final StringProperty deviceId = new SimpleStringProperty();
        private final StringProperty deviceName = new SimpleStringProperty();
        private final ObjectProperty<DeviceType> deviceType = new SimpleObjectProperty<>();

        // Light state properties
        private final BooleanProperty on = new SimpleBooleanProperty(true);
        private final IntegerProperty brightness = new SimpleIntegerProperty(100);
        private final StringProperty color = new SimpleStringProperty("#FFFFFF");

        // Fan state properties
        private final IntegerProperty fanSpeed = new SimpleIntegerProperty(2);

        // Shade state properties
        private final IntegerProperty shadePosition = new SimpleIntegerProperty(100);

        public DeviceConfigItem(String deviceId, String deviceName, DeviceType type) {
            this.deviceId.set(deviceId);
            this.deviceName.set(deviceName);
            this.deviceType.set(type);
        }

        public StringProperty deviceIdProperty() { return deviceId; }
        public StringProperty deviceNameProperty() { return deviceName; }
        public ObjectProperty<DeviceType> deviceTypeProperty() { return deviceType; }
        public BooleanProperty onProperty() { return on; }
        public IntegerProperty brightnessProperty() { return brightness; }
        public StringProperty colorProperty() { return color; }
        public IntegerProperty fanSpeedProperty() { return fanSpeed; }
        public IntegerProperty shadePositionProperty() { return shadePosition; }

        public String getDeviceId() { return deviceId.get(); }
        public String getDeviceName() { return deviceName.get(); }
        public DeviceType getDeviceType() { return deviceType.get(); }

        /**
         * Converts the current property values into a DeviceTargetState.
         */
        public DeviceTargetState toDeviceTargetState() {
            DeviceState state = switch (deviceType.get()) {
                case SWITCHED_LIGHT -> LightState.switched(on.get());
                case DIMMABLE_LIGHT -> LightState.dimmable(on.get(), brightness.get());
                case RGBW_LIGHT -> LightState.rgbw(on.get(), brightness.get(), color.get());
                case FAN -> on.get() ? FanState.atSpeed(fanSpeed.get()) : FanState.off();
                case SHADE -> ShadeState.atPosition(shadePosition.get());
            };
            return new DeviceTargetState(deviceId.get(), state);
        }

        /**
         * Loads values from an existing DeviceTargetState.
         */
        public void loadFromTargetState(DeviceTargetState dts) {
            switch (dts.targetState()) {
                case LightState ls -> {
                    on.set(ls.on());
                    brightness.set(ls.brightness());
                    if (ls.color() != null) {
                        color.set(ls.color());
                    }
                }
                case FanState fs -> {
                    on.set(fs.on());
                    fanSpeed.set(fs.speed() > 0 ? fs.speed() : 1);
                }
                case ShadeState ss -> {
                    shadePosition.set(ss.position());
                    on.set(ss.position() > 0);
                }
            }
        }

        /**
         * Returns a human-readable summary of the configured state.
         */
        public String getStateSummary() {
            return switch (deviceType.get()) {
                case SWITCHED_LIGHT -> on.get() ? "On" : "Off";
                case DIMMABLE_LIGHT -> on.get()
                        ? "On, %d%%".formatted(brightness.get())
                        : "Off";
                case RGBW_LIGHT -> on.get()
                        ? "On, %d%%, %s".formatted(brightness.get(), color.get())
                        : "Off";
                case FAN -> on.get()
                        ? "On, Speed %d".formatted(fanSpeed.get())
                        : "Off";
                case SHADE -> "%d%% open".formatted(shadePosition.get());
            };
        }
    }

    /**
     * Review table row for the final step.
     */
    public static class ReviewItem {
        private final StringProperty deviceName = new SimpleStringProperty();
        private final StringProperty deviceType = new SimpleStringProperty();
        private final StringProperty targetState = new SimpleStringProperty();

        public ReviewItem(String deviceName, String deviceType, String targetState) {
            this.deviceName.set(deviceName);
            this.deviceType.set(deviceType);
            this.targetState.set(targetState);
        }

        public StringProperty deviceNameProperty() { return deviceName; }
        public StringProperty deviceTypeProperty() { return deviceType; }
        public StringProperty targetStateProperty() { return targetState; }
    }

    /**
     * Area item for the area assignment combo box.
     */
    public static class AreaItem {
        private final String id;
        private final String name;

        public AreaItem(String id, String name) {
            this.id = id;
            this.name = name;
        }

        public String getId() { return id; }
        public String getName() { return name; }

        @Override
        public String toString() { return name; }

        @Override
        public boolean equals(Object o) {
            return o instanceof AreaItem ai && id.equals(ai.id);
        }

        @Override
        public int hashCode() { return id.hashCode(); }
    }

    // Dependencies
    private final SceneService sceneService;
    private final DeviceService deviceService;
    private final AreaService areaService;

    // Wizard state
    private final ObjectProperty<WizardStep> currentStep =
            new SimpleObjectProperty<>(WizardStep.NAME_SCENE);
    private final BooleanProperty canGoNext = new SimpleBooleanProperty(false);
    private final BooleanProperty canGoBack = new SimpleBooleanProperty(false);
    private final BooleanProperty canSave = new SimpleBooleanProperty(false);

    // Step 0: Name
    private final StringProperty sceneName = new SimpleStringProperty("");
    private final StringProperty nameValidationError = new SimpleStringProperty("");

    // Step 1: Device selection
    private final ObservableList<DeviceSelectionItem> availableDevices =
            FXCollections.observableArrayList();

    // Step 2: Device configuration
    private final ObservableList<DeviceConfigItem> deviceConfigs =
            FXCollections.observableArrayList();

    // Step 3: Area assignment
    private final ObservableList<AreaItem> availableAreas =
            FXCollections.observableArrayList();
    private final ObjectProperty<AreaItem> selectedArea = new SimpleObjectProperty<>();
    private final BooleanProperty cascade = new SimpleBooleanProperty(false);

    // Step 4: Review
    private final ObservableList<ReviewItem> reviewItems = FXCollections.observableArrayList();

    // Status
    private final StringProperty statusMessage = new SimpleStringProperty("");
    private final BooleanProperty editMode = new SimpleBooleanProperty(false);

    // Edit mode tracking
    private String editingSceneId;

    // Navigation callback
    private Runnable onSaveComplete;

    public SceneBuilderViewModel(SceneService sceneService, DeviceService deviceService,
                                  AreaService areaService) {
        this.sceneService = sceneService;
        this.deviceService = deviceService;
        this.areaService = areaService;

        // Listen for changes that affect navigation validity
        sceneName.addListener((obs, oldVal, newVal) -> updateCanGoNext());
        currentStep.addListener((obs, oldVal, newVal) -> {
            updateCanGoNext();
            updateCanGoBack();
            updateCanSave();
        });
    }

    // ---- Properties ----

    public ObjectProperty<WizardStep> currentStepProperty() { return currentStep; }
    public BooleanProperty canGoNextProperty() { return canGoNext; }
    public BooleanProperty canGoBackProperty() { return canGoBack; }
    public BooleanProperty canSaveProperty() { return canSave; }
    public StringProperty sceneNameProperty() { return sceneName; }
    public StringProperty nameValidationErrorProperty() { return nameValidationError; }
    public ObservableList<DeviceSelectionItem> getAvailableDevices() { return availableDevices; }
    public ObservableList<DeviceConfigItem> getDeviceConfigs() { return deviceConfigs; }
    public ObservableList<AreaItem> getAvailableAreas() { return availableAreas; }
    public ObjectProperty<AreaItem> selectedAreaProperty() { return selectedArea; }
    public BooleanProperty cascadeProperty() { return cascade; }
    public ObservableList<ReviewItem> getReviewItems() { return reviewItems; }
    public StringProperty statusMessageProperty() { return statusMessage; }
    public BooleanProperty editModeProperty() { return editMode; }

    public void setOnSaveComplete(Runnable onSaveComplete) {
        this.onSaveComplete = onSaveComplete;
    }

    // ---- Initialization ----

    /**
     * Initializes the wizard for creating a new scene.
     */
    public void initNewScene() {
        editMode.set(false);
        editingSceneId = null;
        sceneName.set("");
        nameValidationError.set("");
        currentStep.set(WizardStep.NAME_SCENE);
        cascade.set(false);
        selectedArea.set(null);
        deviceConfigs.clear();
        reviewItems.clear();
        statusMessage.set("");

        loadAvailableDevices();
        loadAvailableAreas();
    }

    /**
     * Initializes the wizard for editing an existing scene.
     */
    public void initEditScene(String sceneId) {
        initNewScene();
        editMode.set(true);
        editingSceneId = sceneId;

        sceneService.getScene(sceneId).ifPresent(scene -> {
            sceneName.set(scene.getName());

            // Mark selected devices and configure their states
            Set<String> sceneDeviceIds = new HashSet<>();
            for (DeviceTargetState dts : scene.getDeviceStates()) {
                sceneDeviceIds.add(dts.deviceId());
            }

            for (DeviceSelectionItem dsi : availableDevices) {
                if (sceneDeviceIds.contains(dsi.getDeviceId())) {
                    dsi.selectedProperty().set(true);
                }
            }

            // Build device configs from existing target states
            buildDeviceConfigs();

            // Load existing target states into configs
            for (DeviceTargetState dts : scene.getDeviceStates()) {
                deviceConfigs.stream()
                        .filter(dc -> dc.getDeviceId().equals(dts.deviceId()))
                        .findFirst()
                        .ifPresent(dc -> dc.loadFromTargetState(dts));
            }

            // Load area assignment
            for (var area : areaService.getAllAreas()) {
                List<AreaScene> areaScenes = sceneService.getAreaScenesForArea(area.getId());
                for (AreaScene as : areaScenes) {
                    if (as.sceneId().equals(sceneId)) {
                        availableAreas.stream()
                                .filter(ai -> ai.getId().equals(area.getId()))
                                .findFirst()
                                .ifPresent(ai -> {
                                    selectedArea.set(ai);
                                    cascade.set(as.cascade());
                                });
                        break;
                    }
                }
            }
        });

        updateCanGoNext();
    }

    // ---- Navigation ----

    /**
     * Advances to the next wizard step.
     */
    public void goNext() {
        WizardStep current = currentStep.get();
        if (current.getIndex() >= WizardStep.REVIEW_SAVE.getIndex()) return;

        // Perform step transition logic
        switch (current) {
            case NAME_SCENE -> {
                if (!validateName()) return;
            }
            case SELECT_DEVICES -> {
                buildDeviceConfigs();
                if (deviceConfigs.isEmpty()) {
                    statusMessage.set("Select at least one device");
                    return;
                }
            }
            case CONFIGURE_STATES -> {
                // No special validation needed
            }
            case ASSIGN_AREA -> {
                buildReviewItems();
            }
            default -> {}
        }

        currentStep.set(WizardStep.fromIndex(current.getIndex() + 1));
    }

    /**
     * Goes back to the previous wizard step.
     */
    public void goBack() {
        WizardStep current = currentStep.get();
        if (current.getIndex() <= WizardStep.NAME_SCENE.getIndex()) return;

        currentStep.set(WizardStep.fromIndex(current.getIndex() - 1));
    }

    /**
     * Saves the scene (create or update).
     */
    public void save() {
        if (!validateName()) return;

        try {
            Scene scene;
            if (editMode.get() && editingSceneId != null) {
                scene = sceneService.getScene(editingSceneId).orElseThrow();
                scene.setName(sceneName.get().trim());
                // Clear existing device states and re-add
                List<String> existingIds = scene.getDeviceStates().stream()
                        .map(DeviceTargetState::deviceId)
                        .toList();
                for (String id : existingIds) {
                    scene.removeDeviceState(id);
                }
            } else {
                String id = sceneName.get().trim().toLowerCase()
                        .replaceAll("[^a-z0-9]+", "-")
                        .replaceAll("^-|-$", "");
                scene = new Scene(id, sceneName.get().trim());
            }

            // Add all configured device states
            for (DeviceConfigItem config : deviceConfigs) {
                scene.addDeviceState(config.toDeviceTargetState());
            }

            // Save the scene
            if (editMode.get()) {
                sceneService.updateScene(scene);
            } else {
                sceneService.createScene(scene);
            }

            // Handle area assignment
            handleAreaAssignment(scene.getId());

            statusMessage.set("Scene '%s' saved successfully".formatted(scene.getName()));

            if (onSaveComplete != null) {
                onSaveComplete.run();
            }
        } catch (IllegalArgumentException e) {
            statusMessage.set(e.getMessage());
        } catch (Exception e) {
            statusMessage.set("Error saving scene: " + e.getMessage());
        }
    }

    // ---- Internal Logic ----

    private boolean validateName() {
        String name = sceneName.get();
        if (name == null || name.isBlank()) {
            nameValidationError.set("Scene name is required");
            return false;
        }

        // Check uniqueness (excluding current scene in edit mode)
        boolean duplicate = sceneService.getAllScenes().stream()
                .anyMatch(s -> s.getName().equalsIgnoreCase(name.trim())
                        && !s.getId().equals(editingSceneId));
        if (duplicate) {
            nameValidationError.set("A scene with this name already exists");
            return false;
        }

        nameValidationError.set("");
        return true;
    }

    private void loadAvailableDevices() {
        availableDevices.clear();
        try {
            List<Device> devices = deviceService.discoverDevices().join();
            Map<String, String> areaNames = new HashMap<>();
            for (Area area : areaService.getAllAreas()) {
                areaNames.put(area.getId(), area.getName());
            }

            for (Device device : devices) {
                String areaName = device.getAreaId() != null
                        ? areaNames.getOrDefault(device.getAreaId(), "Unknown")
                        : "Unassigned";
                availableDevices.add(new DeviceSelectionItem(
                        device.getId(), device.getName(), areaName, device.getType()));
            }
        } catch (Exception e) {
            statusMessage.set("Error loading devices: " + e.getMessage());
        }
    }

    private void loadAvailableAreas() {
        availableAreas.clear();
        for (Area area : areaService.getAllAreas()) {
            availableAreas.add(new AreaItem(area.getId(), area.getName()));
        }
    }

    /**
     * Builds device config items from the currently selected devices.
     */
    private void buildDeviceConfigs() {
        // Preserve existing configs for devices that are still selected
        Map<String, DeviceConfigItem> existingConfigs = new HashMap<>();
        for (DeviceConfigItem dc : deviceConfigs) {
            existingConfigs.put(dc.getDeviceId(), dc);
        }

        deviceConfigs.clear();

        for (DeviceSelectionItem dsi : availableDevices) {
            if (dsi.isSelected()) {
                DeviceConfigItem existing = existingConfigs.get(dsi.getDeviceId());
                if (existing != null) {
                    deviceConfigs.add(existing);
                } else {
                    deviceConfigs.add(new DeviceConfigItem(
                            dsi.getDeviceId(), dsi.getDeviceName(), dsi.getDeviceType()));
                }
            }
        }
    }

    private void buildReviewItems() {
        reviewItems.clear();
        for (DeviceConfigItem config : deviceConfigs) {
            String typeName = switch (config.getDeviceType()) {
                case SWITCHED_LIGHT -> "Switched Light";
                case DIMMABLE_LIGHT -> "Dimmable Light";
                case RGBW_LIGHT -> "RGBW Light";
                case FAN -> "Fan";
                case SHADE -> "Shade";
            };
            reviewItems.add(new ReviewItem(
                    config.getDeviceName(),
                    typeName,
                    config.getStateSummary()
            ));
        }
    }

    private void handleAreaAssignment(String sceneId) {
        // Remove any existing area-scene associations for this scene
        for (var area : areaService.getAllAreas()) {
            sceneService.deleteAreaScene(area.getId(), sceneId);
        }

        // Save new assignment if an area is selected
        AreaItem area = selectedArea.get();
        if (area != null) {
            sceneService.saveAreaScene(new AreaScene(area.getId(), sceneId, cascade.get()));
        }
    }

    private void updateCanGoNext() {
        WizardStep step = currentStep.get();
        boolean canNext = switch (step) {
            case NAME_SCENE -> sceneName.get() != null && !sceneName.get().isBlank();
            case SELECT_DEVICES -> availableDevices.stream().anyMatch(DeviceSelectionItem::isSelected);
            case CONFIGURE_STATES -> true;
            case ASSIGN_AREA -> true;
            case REVIEW_SAVE -> false; // Last step, no "next"
        };
        canGoNext.set(canNext);
    }

    private void updateCanGoBack() {
        canGoBack.set(currentStep.get().getIndex() > 0);
    }

    private void updateCanSave() {
        canSave.set(currentStep.get() == WizardStep.REVIEW_SAVE);
    }

    /**
     * Rechecks whether the user can proceed from the SELECT_DEVICES step.
     * Should be called when device selection changes.
     */
    public void onDeviceSelectionChanged() {
        updateCanGoNext();
    }

    /**
     * Returns the number of currently selected devices.
     */
    public int getSelectedDeviceCount() {
        return (int) availableDevices.stream().filter(DeviceSelectionItem::isSelected).count();
    }
}
