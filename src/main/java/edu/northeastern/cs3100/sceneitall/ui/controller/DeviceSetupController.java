package edu.northeastern.cs3100.sceneitall.ui.controller;

import edu.northeastern.cs3100.sceneitall.domain.model.Area;
import edu.northeastern.cs3100.sceneitall.domain.model.Device;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.DeviceSetupViewModel;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.util.StringConverter;

/**
 * Thin FXML controller for DeviceSetupView.
 * Wires FXML elements to DeviceSetupViewModel properties.
 */
public class DeviceSetupController {

    @FXML private Label statusLabel;
    @FXML private Label errorLabel;
    @FXML private Button discoverBtn;
    @FXML private ProgressIndicator progressIndicator;
    @FXML private Label noDevicesLabel;
    @FXML private ListView<Device> deviceListView;
    @FXML private javafx.scene.layout.VBox setupForm;
    @FXML private TextField nameField;
    @FXML private ComboBox<Area> areaComboBox;
    @FXML private Button addDeviceBtn;
    @FXML private javafx.scene.layout.VBox completePanel;
    @FXML private Label successLabel;
    @FXML private Button setupAnotherBtn;
    @FXML private Button goToDashboardBtn;

    private DeviceSetupViewModel viewModel;

    public void setViewModel(DeviceSetupViewModel viewModel) {
        this.viewModel = viewModel;
        bindViewModel();
    }

    private void bindViewModel() {
        // Status and error labels
        statusLabel.textProperty().bind(viewModel.statusMessageProperty());
        errorLabel.textProperty().bind(viewModel.errorMessageProperty());

        // Progress indicator
        progressIndicator.visibleProperty().bind(viewModel.searchingProperty());
        progressIndicator.managedProperty().bind(viewModel.searchingProperty());

        // No devices label
        noDevicesLabel.visibleProperty().bind(viewModel.noDevicesFoundProperty());
        noDevicesLabel.managedProperty().bind(viewModel.noDevicesFoundProperty());

        // Discover button disabled while searching
        discoverBtn.disableProperty().bind(viewModel.searchingProperty());

        // Device list
        deviceListView.setItems(viewModel.getDiscoveredDevices());
        deviceListView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Device device, boolean empty) {
                super.updateItem(device, empty);
                if (empty || device == null) {
                    setText(null);
                    setAccessibleText(null);
                } else {
                    String text = "%s (%s)".formatted(device.getName(), device.getType());
                    setText(text);
                    setAccessibleText(text);
                }
            }
        });

        // Selection listener
        deviceListView.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldVal, newVal) -> {
                    viewModel.selectDevice(newVal);
                    boolean hasSelection = newVal != null;
                    setupForm.setVisible(hasSelection && !viewModel.setupCompleteProperty().get());
                    setupForm.setManaged(hasSelection && !viewModel.setupCompleteProperty().get());
                });

        // Setup form bindings
        nameField.textProperty().bindBidirectional(viewModel.editableNameProperty());

        // Area combo box
        areaComboBox.setItems(viewModel.getAvailableAreas());
        areaComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Area area) {
                return area == null ? "" : area.getName();
            }

            @Override
            public Area fromString(String string) { return null; }
        });
        areaComboBox.valueProperty().bindBidirectional(viewModel.selectedAreaProperty());

        // Complete panel bindings
        viewModel.setupCompleteProperty().addListener((obs, oldVal, newVal) -> {
            completePanel.setVisible(newVal);
            completePanel.setManaged(newVal);
            setupForm.setVisible(!newVal && viewModel.selectedDeviceProperty().get() != null);
            setupForm.setManaged(!newVal && viewModel.selectedDeviceProperty().get() != null);
            if (newVal) {
                successLabel.setText(viewModel.statusMessageProperty().get());
            }
        });
    }

    @FXML
    private void onDiscover() {
        if (viewModel == null) return;
        viewModel.startDiscovery().thenRun(() ->
                Platform.runLater(() -> {
                    // UI updated through bindings
                }));
    }

    @FXML
    private void onAddDevice() {
        if (viewModel != null) {
            viewModel.addDevice();
        }
    }

    @FXML
    private void onSetupAnother() {
        if (viewModel != null) {
            viewModel.setupAnother();
        }
    }

    @FXML
    private void onGoToDashboard() {
        // Navigate back to dashboard - handled by MainViewController
        // For now, just clear the setup state
        if (viewModel != null) {
            viewModel.setupAnother();
        }
    }
}
