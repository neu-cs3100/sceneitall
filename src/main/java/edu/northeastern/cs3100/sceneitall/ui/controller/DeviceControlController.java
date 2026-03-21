package edu.northeastern.cs3100.sceneitall.ui.controller;

import edu.northeastern.cs3100.sceneitall.domain.model.Area;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.DeviceControlViewModel;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/**
 * Thin FXML controller for DeviceControlView.
 * Wires FXML elements to DeviceControlViewModel properties.
 */
public class DeviceControlController {

    // Status/Error
    @FXML private Label statusLabel;
    @FXML private Label errorLabel;

    // Device info
    @FXML private TextField nameField;
    @FXML private Label typeLabel;
    @FXML private ComboBox<Area> areaComboBox;
    @FXML private Label availabilityLabel;
    @FXML private Button saveChangesBtn;

    // Power toggle
    @FXML private HBox powerToggleBox;
    @FXML private ToggleButton powerToggle;
    @FXML private Label powerStatusLabel;

    // Light brightness
    @FXML private VBox brightnessBox;
    @FXML private Slider brightnessSlider;
    @FXML private Label brightnessValueLabel;

    // Light color
    @FXML private HBox colorBox;
    @FXML private TextField colorField;
    @FXML private Button applyColorBtn;

    // Fan speed
    @FXML private VBox fanSpeedBox;
    @FXML private RadioButton speed1;
    @FXML private RadioButton speed2;
    @FXML private RadioButton speed3;
    @FXML private RadioButton speed4;

    // Shade
    @FXML private VBox shadePositionBox;
    @FXML private Slider shadeSlider;
    @FXML private Label shadePositionLabel;

    // Apply
    @FXML private Button applyControlBtn;

    private DeviceControlViewModel viewModel;
    private ToggleGroup speedGroup;

    public void setViewModel(DeviceControlViewModel viewModel) {
        this.viewModel = viewModel;
        bindViewModel();
    }

    private void bindViewModel() {
        // Status and error
        statusLabel.textProperty().bind(viewModel.statusMessageProperty());
        errorLabel.textProperty().bind(viewModel.errorMessageProperty());

        // Device info
        nameField.textProperty().bindBidirectional(viewModel.deviceNameProperty());
        typeLabel.textProperty().bind(viewModel.deviceTypeLabelProperty());

        // Area combo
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

        // Availability
        viewModel.deviceAvailableProperty().addListener((obs, oldVal, newVal) ->
                availabilityLabel.setText(newVal ? "Available" : "Unavailable"));
        availabilityLabel.setText(viewModel.deviceAvailableProperty().get() ? "Available" : "Unavailable");

        // Power toggle
        viewModel.powerOnProperty().addListener((obs, oldVal, newVal) -> {
            powerToggle.setSelected(newVal);
            powerToggle.setText(newVal ? "ON" : "OFF");
            powerStatusLabel.setText(newVal ? "ON" : "OFF");
        });
        // Initialize
        powerToggle.setSelected(viewModel.powerOnProperty().get());
        powerToggle.setText(viewModel.powerOnProperty().get() ? "ON" : "OFF");
        powerStatusLabel.setText(viewModel.powerOnProperty().get() ? "ON" : "OFF");

        // Show power toggle for lights and fans (not shades - shades use position)
        powerToggleBox.visibleProperty().bind(
                viewModel.isLightProperty().or(viewModel.isFanProperty()));
        powerToggleBox.managedProperty().bind(
                viewModel.isLightProperty().or(viewModel.isFanProperty()));

        // Brightness controls
        brightnessBox.visibleProperty().bind(viewModel.isDimmableProperty());
        brightnessBox.managedProperty().bind(viewModel.isDimmableProperty());
        brightnessSlider.valueProperty().bindBidirectional(viewModel.brightnessProperty());
        viewModel.brightnessProperty().addListener((obs, oldVal, newVal) ->
                brightnessValueLabel.setText(newVal.intValue() + "%"));
        brightnessValueLabel.setText(viewModel.brightnessProperty().get() + "%");

        // Color controls
        colorBox.visibleProperty().bind(viewModel.isRgbwProperty());
        colorBox.managedProperty().bind(viewModel.isRgbwProperty());
        colorField.textProperty().bindBidirectional(viewModel.colorHexProperty());

        // Fan speed controls
        fanSpeedBox.visibleProperty().bind(viewModel.isFanProperty());
        fanSpeedBox.managedProperty().bind(viewModel.isFanProperty());
        setupFanSpeedGroup();

        // Shade controls
        shadePositionBox.visibleProperty().bind(viewModel.isShadeProperty());
        shadePositionBox.managedProperty().bind(viewModel.isShadeProperty());
        shadeSlider.valueProperty().bindBidirectional(viewModel.shadePositionProperty());
        shadePositionLabel.textProperty().bind(viewModel.shadePositionLabelProperty());
    }

    private void setupFanSpeedGroup() {
        speedGroup = new ToggleGroup();
        speed1.setToggleGroup(speedGroup);
        speed2.setToggleGroup(speedGroup);
        speed3.setToggleGroup(speedGroup);
        speed4.setToggleGroup(speedGroup);

        speed1.setUserData(1);
        speed2.setUserData(2);
        speed3.setUserData(3);
        speed4.setUserData(4);

        // Sync VM -> Radio
        viewModel.fanSpeedProperty().addListener((obs, oldVal, newVal) -> {
            int speed = newVal.intValue();
            switch (speed) {
                case 1 -> speed1.setSelected(true);
                case 2 -> speed2.setSelected(true);
                case 3 -> speed3.setSelected(true);
                case 4 -> speed4.setSelected(true);
                default -> speedGroup.selectToggle(null);
            }
        });

        // Sync Radio -> VM
        speedGroup.selectedToggleProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && newVal.getUserData() instanceof Integer speed) {
                viewModel.fanSpeedProperty().set(speed);
            }
        });

        // Initialize
        int currentSpeed = viewModel.fanSpeedProperty().get();
        switch (currentSpeed) {
            case 1 -> speed1.setSelected(true);
            case 2 -> speed2.setSelected(true);
            case 3 -> speed3.setSelected(true);
            case 4 -> speed4.setSelected(true);
        }
    }

    @FXML
    private void onPowerToggle() {
        if (viewModel != null) {
            viewModel.togglePower();
        }
    }

    @FXML
    private void onApplyControl() {
        if (viewModel != null) {
            viewModel.applyControl();
        }
    }

    @FXML
    private void onSaveChanges() {
        if (viewModel != null) {
            viewModel.saveChanges();
        }
    }
}
