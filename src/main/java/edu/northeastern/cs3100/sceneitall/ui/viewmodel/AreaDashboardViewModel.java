package edu.northeastern.cs3100.sceneitall.ui.viewmodel;

import edu.northeastern.cs3100.sceneitall.domain.model.*;
import edu.northeastern.cs3100.sceneitall.domain.port.DeviceStateListener;
import edu.northeastern.cs3100.sceneitall.domain.service.AreaService;
import edu.northeastern.cs3100.sceneitall.domain.service.DeviceService;
import edu.northeastern.cs3100.sceneitall.domain.service.SceneService;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.*;

/**
 * ViewModel for the Area Dashboard view.
 * Exposes observable properties that the controller binds to FXML elements.
 * Contains NO javafx.scene imports — only javafx.beans and javafx.collections.
 */
public class AreaDashboardViewModel {

    private final DeviceService deviceService;
    private final AreaService areaService;
    private final SceneService sceneService;

    // Current area
    private final StringProperty currentAreaName = new SimpleStringProperty("");
    private final StringProperty currentAreaId = new SimpleStringProperty("");

    // Breadcrumb path: list of area names from root to current
    private final ObservableList<BreadcrumbItem> breadcrumbs = FXCollections.observableArrayList();

    // Devices in the current area
    private final ObservableList<DeviceViewModel> devices = FXCollections.observableArrayList();

    // Child areas of the current area
    private final ObservableList<ChildAreaItem> childAreas = FXCollections.observableArrayList();

    // Scenes available for the current area
    private final ObservableList<Scene> availableScenes = FXCollections.observableArrayList();

    // Status message for feedback
    private final StringProperty statusMessage = new SimpleStringProperty("");

    // Listener for real-time state updates
    private final DeviceStateListener stateListener;

    public AreaDashboardViewModel(DeviceService deviceService, AreaService areaService,
                                   SceneService sceneService) {
        this.deviceService = deviceService;
        this.areaService = areaService;
        this.sceneService = sceneService;

        this.stateListener = this::onDeviceStateChanged;
        deviceService.subscribeToStateChanges(stateListener);

        // Navigate to root "home" area on start
        navigateToArea("home");
    }

    /**
     * Navigate to the given area, updating all observable state.
     */
    public void navigateToArea(String areaId) {
        Optional<Area> areaOpt = areaService.getArea(areaId);
        if (areaOpt.isEmpty()) return;

        Area area = areaOpt.get();
        currentAreaId.set(areaId);
        currentAreaName.set(area.getName());

        // Build breadcrumbs
        buildBreadcrumbs(area);

        // Load devices
        loadDevices(area);

        // Load child areas
        loadChildAreas(areaId);

        // Load scenes
        loadScenes(areaId);

        statusMessage.set("");
    }

    private void buildBreadcrumbs(Area area) {
        List<BreadcrumbItem> path = new ArrayList<>();
        Area current = area;
        while (current != null) {
            path.addFirst(new BreadcrumbItem(current.getId(), current.getName()));
            if (current.getParentId() != null) {
                current = areaService.getArea(current.getParentId()).orElse(null);
            } else {
                current = null;
            }
        }
        breadcrumbs.setAll(path);
    }

    private void loadDevices(Area area) {
        List<Device> areaDevices = deviceService.getDevicesInArea(area.getId());
        List<DeviceViewModel> vms = areaDevices.stream()
                .map(device -> {
                    DeviceState state = deviceService.getDeviceState(device.getId()).join();
                    return new DeviceViewModel(device, state);
                })
                .toList();
        devices.setAll(vms);
    }

    private void loadChildAreas(String areaId) {
        List<Area> children = areaService.getChildAreas(areaId);
        List<ChildAreaItem> items = children.stream()
                .map(a -> new ChildAreaItem(a.getId(), a.getName(), a.getDeviceIds().size(), a.getChildAreaIds().size()))
                .toList();
        childAreas.setAll(items);
    }

    private void loadScenes(String areaId) {
        List<Scene> scenes = sceneService.getScenesForArea(areaId);
        availableScenes.setAll(scenes);
    }

    /**
     * Toggle a device on/off.
     */
    public void toggleDevice(String deviceId) {
        devices.stream()
                .filter(d -> d.getDeviceId().equals(deviceId))
                .findFirst()
                .ifPresent(dvm -> {
                    DeviceState newState = computeToggledState(dvm);
                    deviceService.controlDevice(deviceId, newState);
                });
    }

    private DeviceState computeToggledState(DeviceViewModel dvm) {
        DeviceState current = dvm.getState();
        return switch (current) {
            case LightState ls -> {
                boolean newOn = !ls.on();
                yield new LightState(newOn, newOn ? (ls.brightness() > 0 ? ls.brightness() : 100) : 0, ls.color());
            }
            case FanState fs -> {
                if (fs.on()) {
                    yield FanState.off();
                } else {
                    yield FanState.atSpeed(fs.speed() > 0 ? fs.speed() : 2);
                }
            }
            case ShadeState ss -> {
                yield ss.position() > 0 ? ShadeState.closed() : ShadeState.open();
            }
        };
    }

    /**
     * Activate a scene by ID.
     */
    public void activateScene(String sceneId) {
        sceneService.activateScene(sceneId);
        statusMessage.set("Scene activated");
        // Devices will update via listener
    }

    /**
     * Called when a device's state changes (via DeviceStateListener).
     */
    private void onDeviceStateChanged(String deviceId, DeviceState newState) {
        for (int i = 0; i < devices.size(); i++) {
            DeviceViewModel dvm = devices.get(i);
            if (dvm.getDeviceId().equals(deviceId)) {
                dvm.updateState(newState);
                // Trigger list change for UI update
                devices.set(i, dvm);
                break;
            }
        }
    }

    /**
     * Clean up listener when the view is disposed.
     */
    public void dispose() {
        deviceService.unsubscribeFromStateChanges(stateListener);
    }

    // --- Observable properties ---

    public StringProperty currentAreaNameProperty() { return currentAreaName; }
    public StringProperty currentAreaIdProperty() { return currentAreaId; }
    public ObservableList<BreadcrumbItem> getBreadcrumbs() { return breadcrumbs; }
    public ObservableList<DeviceViewModel> getDevices() { return devices; }
    public ObservableList<ChildAreaItem> getChildAreas() { return childAreas; }
    public ObservableList<Scene> getAvailableScenes() { return availableScenes; }
    public StringProperty statusMessageProperty() { return statusMessage; }

    // --- Inner data classes ---

    /**
     * Represents a breadcrumb navigation item.
     */
    public record BreadcrumbItem(String areaId, String name) {}

    /**
     * Represents a child area tile.
     */
    public record ChildAreaItem(String areaId, String name, int deviceCount, int childCount) {}

    /**
     * ViewModel for a single device within the dashboard.
     */
    public static class DeviceViewModel {
        private final StringProperty deviceId = new SimpleStringProperty();
        private final StringProperty name = new SimpleStringProperty();
        private final ObjectProperty<DeviceType> deviceType = new SimpleObjectProperty<>();
        private final BooleanProperty on = new SimpleBooleanProperty();
        private final StringProperty stateDescription = new SimpleStringProperty();
        private final StringProperty icon = new SimpleStringProperty();
        private final ObjectProperty<DeviceState> state = new SimpleObjectProperty<>();

        public DeviceViewModel(Device device, DeviceState state) {
            this.deviceId.set(device.getId());
            this.name.set(device.getName());
            this.deviceType.set(device.getType());
            updateState(state);
        }

        public void updateState(DeviceState newState) {
            this.state.set(newState);
            switch (newState) {
                case LightState ls -> {
                    on.set(ls.on());
                    icon.set("\uD83D\uDCA1"); // light bulb
                    if (ls.on()) {
                        stateDescription.set("On" + (ls.brightness() < 100 ? " \u00B7 " + ls.brightness() + "%" : ""));
                    } else {
                        stateDescription.set("Off");
                    }
                }
                case FanState fs -> {
                    on.set(fs.on());
                    icon.set("\uD83C\uDF00"); // cyclone
                    if (fs.on()) {
                        stateDescription.set("Speed " + fs.speed());
                    } else {
                        stateDescription.set("Off");
                    }
                }
                case ShadeState ss -> {
                    on.set(ss.position() > 0);
                    icon.set("\uD83E\uDE9F"); // window with blinds - using generic window
                    if (ss.position() == 100) {
                        stateDescription.set("Open");
                    } else if (ss.position() == 0) {
                        stateDescription.set("Closed");
                    } else {
                        stateDescription.set(ss.position() + "% open");
                    }
                }
            }
        }

        public String getDeviceId() { return deviceId.get(); }
        public StringProperty deviceIdProperty() { return deviceId; }
        public String getName() { return name.get(); }
        public StringProperty nameProperty() { return name; }
        public DeviceType getDeviceType() { return deviceType.get(); }
        public ObjectProperty<DeviceType> deviceTypeProperty() { return deviceType; }
        public boolean isOn() { return on.get(); }
        public BooleanProperty onProperty() { return on; }
        public String getStateDescription() { return stateDescription.get(); }
        public StringProperty stateDescriptionProperty() { return stateDescription; }
        public String getIcon() { return icon.get(); }
        public StringProperty iconProperty() { return icon; }
        public DeviceState getState() { return state.get(); }
        public ObjectProperty<DeviceState> stateProperty() { return state; }
    }
}
