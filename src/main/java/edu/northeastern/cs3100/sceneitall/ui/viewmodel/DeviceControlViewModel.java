package edu.northeastern.cs3100.sceneitall.ui.viewmodel;

import edu.northeastern.cs3100.sceneitall.domain.model.*;
import edu.northeastern.cs3100.sceneitall.domain.port.DeviceStateListener;
import edu.northeastern.cs3100.sceneitall.domain.service.AreaService;
import edu.northeastern.cs3100.sceneitall.domain.service.DeviceService;

import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.List;

/**
 * ViewModel for controlling a single device.
 * Exposes type-specific properties based on the device's DeviceType.
 * Subscribes to real-time state changes via DeviceStateListener.
 */
public class DeviceControlViewModel {

    private final DeviceService deviceService;
    private final AreaService areaService;

    // Device info
    private final ObjectProperty<Device> device = new SimpleObjectProperty<>();
    private final StringProperty deviceName = new SimpleStringProperty("");
    private final StringProperty deviceTypeLabel = new SimpleStringProperty("");
    private final BooleanProperty deviceAvailable = new SimpleBooleanProperty(true);
    private final ObjectProperty<Area> selectedArea = new SimpleObjectProperty<>();
    private final ObservableList<Area> availableAreas = FXCollections.observableArrayList();

    // Common control
    private final BooleanProperty powerOn = new SimpleBooleanProperty(false);

    // Light-specific
    private final IntegerProperty brightness = new SimpleIntegerProperty(0);
    private final StringProperty colorHex = new SimpleStringProperty("");

    // Fan-specific
    private final IntegerProperty fanSpeed = new SimpleIntegerProperty(0);

    // Shade-specific
    private final IntegerProperty shadePosition = new SimpleIntegerProperty(0);
    private final StringProperty shadePositionLabel = new SimpleStringProperty("Closed");

    // Type visibility flags
    private final BooleanProperty isLight = new SimpleBooleanProperty(false);
    private final BooleanProperty isDimmable = new SimpleBooleanProperty(false);
    private final BooleanProperty isRgbw = new SimpleBooleanProperty(false);
    private final BooleanProperty isFan = new SimpleBooleanProperty(false);
    private final BooleanProperty isShade = new SimpleBooleanProperty(false);

    // Status messages
    private final StringProperty statusMessage = new SimpleStringProperty("");
    private final StringProperty errorMessage = new SimpleStringProperty("");

    // Listener for real-time state updates
    private final DeviceStateListener stateListener;

    public DeviceControlViewModel(DeviceService deviceService, AreaService areaService) {
        this.deviceService = deviceService;
        this.areaService = areaService;

        this.stateListener = (deviceId, newState) -> {
            Device currentDevice = device.get();
            if (currentDevice != null && currentDevice.getId().equals(deviceId)) {
                applyState(newState);
            }
        };

        // Update shade label when position changes
        shadePosition.addListener((obs, oldVal, newVal) -> {
            int pos = newVal.intValue();
            if (pos == 0) {
                shadePositionLabel.set("Closed");
            } else if (pos == 100) {
                shadePositionLabel.set("Open");
            } else {
                shadePositionLabel.set(pos + "%");
            }
        });

        loadAreas();
    }

    private void loadAreas() {
        List<Area> areas = areaService.getAllAreas();
        availableAreas.setAll(areas);
    }

    /** Load a device for control. Subscribes to state changes. */
    public void loadDevice(Device dev) {
        // Unsubscribe from previous device
        deviceService.unsubscribeFromStateChanges(stateListener);

        this.device.set(dev);
        this.deviceName.set(dev.getName());
        this.deviceAvailable.set(dev.isAvailable());
        this.errorMessage.set("");
        this.statusMessage.set("");

        DeviceType type = dev.getType();
        this.deviceTypeLabel.set(formatDeviceType(type));

        // Set type flags
        isLight.set(type == DeviceType.SWITCHED_LIGHT || type == DeviceType.DIMMABLE_LIGHT || type == DeviceType.RGBW_LIGHT);
        isDimmable.set(type == DeviceType.DIMMABLE_LIGHT || type == DeviceType.RGBW_LIGHT);
        isRgbw.set(type == DeviceType.RGBW_LIGHT);
        isFan.set(type == DeviceType.FAN);
        isShade.set(type == DeviceType.SHADE);

        // Set current area selection
        if (dev.getAreaId() != null) {
            availableAreas.stream()
                    .filter(a -> a.getId().equals(dev.getAreaId()))
                    .findFirst()
                    .ifPresent(selectedArea::set);
        } else {
            selectedArea.set(null);
        }

        // Load current state
        deviceService.getDeviceState(dev.getId())
                .thenAccept(this::applyState)
                .exceptionally(ex -> {
                    errorMessage.set("Failed to load device state: " + ex.getMessage());
                    return null;
                });

        // Subscribe to real-time state changes
        deviceService.subscribeToStateChanges(stateListener);
    }

    /** Apply a DeviceState to the ViewModel properties. */
    private void applyState(DeviceState state) {
        switch (state) {
            case LightState ls -> {
                powerOn.set(ls.on());
                brightness.set(ls.brightness());
                colorHex.set(ls.color() != null ? ls.color() : "");
            }
            case FanState fs -> {
                powerOn.set(fs.on());
                fanSpeed.set(fs.speed());
            }
            case ShadeState ss -> {
                shadePosition.set(ss.position());
                // Shades don't have a power toggle in the traditional sense;
                // position > 0 means "open"
                powerOn.set(ss.position() > 0);
            }
        }
    }

    /** Send the current control state to the device. */
    public void applyControl() {
        Device dev = device.get();
        if (dev == null) {
            errorMessage.set("No device loaded.");
            return;
        }

        DeviceState targetState = buildTargetState(dev.getType());
        if (targetState == null) return;

        deviceService.controlDevice(dev.getId(), targetState)
                .thenRun(() -> {
                    statusMessage.set("Command sent successfully.");
                    errorMessage.set("");
                })
                .exceptionally(ex -> {
                    errorMessage.set("Control failed: " + ex.getMessage());
                    return null;
                });
    }

    /** Toggle power on/off and immediately send command. */
    public void togglePower() {
        boolean newPower = !powerOn.get();
        powerOn.set(newPower);

        Device dev = device.get();
        if (dev == null) return;

        DeviceState targetState = buildTargetState(dev.getType());
        if (targetState != null) {
            deviceService.controlDevice(dev.getId(), targetState)
                    .exceptionally(ex -> {
                        errorMessage.set("Toggle failed: " + ex.getMessage());
                        return null;
                    });
        }
    }

    /** Build the appropriate DeviceState from current property values. */
    private DeviceState buildTargetState(DeviceType type) {
        return switch (type) {
            case SWITCHED_LIGHT -> LightState.switched(powerOn.get());
            case DIMMABLE_LIGHT -> LightState.dimmable(powerOn.get(), brightness.get());
            case RGBW_LIGHT -> LightState.rgbw(powerOn.get(), brightness.get(),
                    colorHex.get().isBlank() ? null : colorHex.get());
            case FAN -> powerOn.get() ? FanState.atSpeed(Math.max(1, fanSpeed.get())) : FanState.off();
            case SHADE -> ShadeState.atPosition(shadePosition.get());
        };
    }

    /** Save name/area edits. */
    public void saveChanges() {
        Device dev = device.get();
        if (dev == null) {
            errorMessage.set("No device loaded.");
            return;
        }

        String name = deviceName.get();
        if (name == null || name.isBlank()) {
            errorMessage.set("Device name cannot be empty.");
            return;
        }

        dev.setName(name.trim());

        Area area = selectedArea.get();
        if (area != null) {
            deviceService.assignToArea(dev, area.getId());
        }

        statusMessage.set("Changes saved.");
        errorMessage.set("");
    }

    /** Cleanup: unsubscribe from state changes. */
    public void dispose() {
        deviceService.unsubscribeFromStateChanges(stateListener);
    }

    private String formatDeviceType(DeviceType type) {
        return switch (type) {
            case SWITCHED_LIGHT -> "Switched Light";
            case DIMMABLE_LIGHT -> "Dimmable Light";
            case RGBW_LIGHT -> "RGBW Light";
            case FAN -> "Fan";
            case SHADE -> "Shade";
        };
    }

    // Property accessors
    public ObjectProperty<Device> deviceProperty() { return device; }
    public StringProperty deviceNameProperty() { return deviceName; }
    public StringProperty deviceTypeLabelProperty() { return deviceTypeLabel; }
    public BooleanProperty deviceAvailableProperty() { return deviceAvailable; }
    public ObjectProperty<Area> selectedAreaProperty() { return selectedArea; }
    public ObservableList<Area> getAvailableAreas() { return availableAreas; }

    public BooleanProperty powerOnProperty() { return powerOn; }
    public IntegerProperty brightnessProperty() { return brightness; }
    public StringProperty colorHexProperty() { return colorHex; }
    public IntegerProperty fanSpeedProperty() { return fanSpeed; }
    public IntegerProperty shadePositionProperty() { return shadePosition; }
    public StringProperty shadePositionLabelProperty() { return shadePositionLabel; }

    public BooleanProperty isLightProperty() { return isLight; }
    public BooleanProperty isDimmableProperty() { return isDimmable; }
    public BooleanProperty isRgbwProperty() { return isRgbw; }
    public BooleanProperty isFanProperty() { return isFan; }
    public BooleanProperty isShadeProperty() { return isShade; }

    public StringProperty statusMessageProperty() { return statusMessage; }
    public StringProperty errorMessageProperty() { return errorMessage; }
}
