package edu.northeastern.cs3100.sceneitall.ui.viewmodel;

import edu.northeastern.cs3100.sceneitall.domain.model.Area;
import edu.northeastern.cs3100.sceneitall.domain.model.Device;
import edu.northeastern.cs3100.sceneitall.domain.service.AreaService;
import edu.northeastern.cs3100.sceneitall.domain.service.DeviceService;

import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * ViewModel for device discovery and setup.
 * Manages discovery state, discovered device list, and setup workflow.
 */
public class DeviceSetupViewModel {

    private final DeviceService deviceService;
    private final AreaService areaService;

    // Observable state
    private final BooleanProperty searching = new SimpleBooleanProperty(false);
    private final BooleanProperty setupComplete = new SimpleBooleanProperty(false);
    private final StringProperty statusMessage = new SimpleStringProperty("");
    private final StringProperty errorMessage = new SimpleStringProperty("");
    private final ObservableList<Device> discoveredDevices = FXCollections.observableArrayList();
    private final ObservableList<Area> availableAreas = FXCollections.observableArrayList();
    private final ObjectProperty<Device> selectedDevice = new SimpleObjectProperty<>();
    private final StringProperty editableName = new SimpleStringProperty("");
    private final ObjectProperty<Area> selectedArea = new SimpleObjectProperty<>();
    private final BooleanProperty noDevicesFound = new SimpleBooleanProperty(false);

    public DeviceSetupViewModel(DeviceService deviceService, AreaService areaService) {
        this.deviceService = deviceService;
        this.areaService = areaService;
        loadAreas();
    }

    /** Load available areas for assignment. */
    private void loadAreas() {
        List<Area> areas = areaService.getAllAreas();
        availableAreas.setAll(areas);
    }

    /** Start device discovery. */
    public CompletableFuture<Void> startDiscovery() {
        searching.set(true);
        noDevicesFound.set(false);
        setupComplete.set(false);
        errorMessage.set("");
        statusMessage.set("Searching for devices...");
        discoveredDevices.clear();

        return deviceService.discoverDevices()
                .thenAccept(devices -> {
                    discoveredDevices.setAll(devices);
                    searching.set(false);
                    if (devices.isEmpty()) {
                        noDevicesFound.set(true);
                        statusMessage.set("No devices found. Check your network and try again.");
                    } else {
                        statusMessage.set("Found %d device(s). Select one to set up.".formatted(devices.size()));
                    }
                })
                .exceptionally(ex -> {
                    searching.set(false);
                    noDevicesFound.set(true);
                    errorMessage.set("Discovery failed: " + ex.getMessage());
                    statusMessage.set("Discovery failed.");
                    return null;
                });
    }

    /** Select a device for setup. */
    public void selectDevice(Device device) {
        selectedDevice.set(device);
        editableName.set(device != null ? device.getName() : "");
        setupComplete.set(false);
        errorMessage.set("");

        if (device != null && device.getAreaId() != null) {
            availableAreas.stream()
                    .filter(a -> a.getId().equals(device.getAreaId()))
                    .findFirst()
                    .ifPresent(selectedArea::set);
        } else {
            selectedArea.set(null);
        }
    }

    /** Confirm device setup (rename + assign area). */
    public void addDevice() {
        Device device = selectedDevice.get();
        if (device == null) {
            errorMessage.set("No device selected.");
            return;
        }

        String name = editableName.get();
        if (name == null || name.isBlank()) {
            errorMessage.set("Device name cannot be empty.");
            return;
        }

        device.setName(name.trim());

        Area area = selectedArea.get();
        if (area != null) {
            deviceService.assignToArea(device, area.getId());
        }

        setupComplete.set(true);
        errorMessage.set("");
        statusMessage.set("Device \"%s\" set up successfully!".formatted(device.getName()));
    }

    /** Reset for setting up another device. */
    public void setupAnother() {
        setupComplete.set(false);
        selectedDevice.set(null);
        editableName.set("");
        selectedArea.set(null);
        statusMessage.set("Found %d device(s). Select one to set up.".formatted(discoveredDevices.size()));
    }

    // Property accessors
    public BooleanProperty searchingProperty() { return searching; }
    public BooleanProperty setupCompleteProperty() { return setupComplete; }
    public StringProperty statusMessageProperty() { return statusMessage; }
    public StringProperty errorMessageProperty() { return errorMessage; }
    public ObservableList<Device> getDiscoveredDevices() { return discoveredDevices; }
    public ObservableList<Area> getAvailableAreas() { return availableAreas; }
    public ObjectProperty<Device> selectedDeviceProperty() { return selectedDevice; }
    public StringProperty editableNameProperty() { return editableName; }
    public ObjectProperty<Area> selectedAreaProperty() { return selectedArea; }
    public BooleanProperty noDevicesFoundProperty() { return noDevicesFound; }
}
