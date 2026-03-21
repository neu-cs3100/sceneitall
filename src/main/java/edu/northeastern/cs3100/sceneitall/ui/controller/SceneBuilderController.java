package edu.northeastern.cs3100.sceneitall.ui.controller;

import edu.northeastern.cs3100.sceneitall.domain.model.DeviceType;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.SceneBuilderViewModel;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.SceneBuilderViewModel.*;
import javafx.beans.binding.Bindings;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Thin FXML controller for the scene builder wizard.
 * Wires FXML elements to SceneBuilderViewModel properties.
 */
public class SceneBuilderController {

    // Header
    @FXML private Label wizardTitle;
    @FXML private Label stepIndicator;
    @FXML private Label statusLabel;

    // Wizard content panes
    @FXML private VBox stepNameScene;
    @FXML private VBox stepSelectDevices;
    @FXML private VBox stepConfigureStates;
    @FXML private VBox stepAssignArea;
    @FXML private VBox stepReview;

    // Step 0: Name
    @FXML private TextField sceneNameField;
    @FXML private Label nameErrorLabel;

    // Step 1: Device selection
    @FXML private TableView<DeviceSelectionItem> deviceSelectionTable;
    @FXML private TableColumn<DeviceSelectionItem, Boolean> selectColumn;
    @FXML private TableColumn<DeviceSelectionItem, String> deviceNameColumn;
    @FXML private TableColumn<DeviceSelectionItem, String> deviceAreaColumn;
    @FXML private TableColumn<DeviceSelectionItem, String> deviceTypeColumn;
    @FXML private Label selectedCountLabel;

    // Step 2: Configure states
    @FXML private VBox configContainer;

    // Step 3: Area assignment
    @FXML private ComboBox<AreaItem> areaCombo;
    @FXML private CheckBox cascadeCheck;

    // Step 4: Review
    @FXML private Label reviewSceneName;
    @FXML private Label reviewAreaName;
    @FXML private TableView<ReviewItem> reviewTable;
    @FXML private TableColumn<ReviewItem, String> reviewDeviceColumn;
    @FXML private TableColumn<ReviewItem, String> reviewTypeColumn;
    @FXML private TableColumn<ReviewItem, String> reviewStateColumn;

    // Navigation buttons
    @FXML private Button cancelBtn;
    @FXML private Button backBtn;
    @FXML private Button nextBtn;
    @FXML private Button saveBtn;

    private SceneBuilderViewModel viewModel;

    public void setViewModel(SceneBuilderViewModel viewModel) {
        this.viewModel = viewModel;
        bindViewModel();
    }

    @SuppressWarnings("unchecked")
    private void bindViewModel() {
        // Title binding
        wizardTitle.textProperty().bind(
                Bindings.when(viewModel.editModeProperty())
                        .then("Edit Scene")
                        .otherwise("New Scene"));

        // Step indicator
        viewModel.currentStepProperty().addListener((obs, oldStep, newStep) -> {
            stepIndicator.setText("Step %d of 5".formatted(newStep.getIndex() + 1));
            showStep(newStep);
        });
        stepIndicator.setText("Step 1 of 5");

        // Status
        statusLabel.textProperty().bind(viewModel.statusMessageProperty());

        // Step 0: Name
        sceneNameField.textProperty().bindBidirectional(viewModel.sceneNameProperty());
        nameErrorLabel.textProperty().bind(viewModel.nameValidationErrorProperty());

        // Step 1: Device selection
        deviceSelectionTable.setItems(viewModel.getAvailableDevices());
        selectColumn.setCellValueFactory(data -> data.getValue().selectedProperty());
        selectColumn.setCellFactory(col -> new TableCell<>() {
            private final CheckBox checkBox = new CheckBox();
            {
                checkBox.setAccessibleText("Select device");
                checkBox.setAccessibleHelp("Check to include this device in the scene");
            }

            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    DeviceSelectionItem dsi = getTableView().getItems().get(getIndex());
                    checkBox.setSelected(dsi.isSelected());
                    checkBox.setOnAction(e -> {
                        dsi.selectedProperty().set(checkBox.isSelected());
                        viewModel.onDeviceSelectionChanged();
                        updateSelectedCount();
                    });
                    setGraphic(checkBox);
                }
            }
        });
        deviceNameColumn.setCellValueFactory(data -> data.getValue().deviceNameProperty());
        deviceAreaColumn.setCellValueFactory(data -> data.getValue().areaNameProperty());
        deviceTypeColumn.setCellValueFactory(data ->
                data.getValue().deviceTypeProperty().asString());

        // Step 3: Area assignment
        areaCombo.setItems(viewModel.getAvailableAreas());
        areaCombo.valueProperty().bindBidirectional(viewModel.selectedAreaProperty());
        cascadeCheck.selectedProperty().bindBidirectional(viewModel.cascadeProperty());

        // Step 4: Review
        reviewTable.setItems(viewModel.getReviewItems());
        reviewDeviceColumn.setCellValueFactory(data -> data.getValue().deviceNameProperty());
        reviewTypeColumn.setCellValueFactory(data -> data.getValue().deviceTypeProperty());
        reviewStateColumn.setCellValueFactory(data -> data.getValue().targetStateProperty());

        // Navigation button state
        backBtn.disableProperty().bind(viewModel.canGoBackProperty().not());
        nextBtn.disableProperty().bind(viewModel.canGoNextProperty().not());
        saveBtn.disableProperty().bind(viewModel.canSaveProperty().not());

        // Show/hide next vs save based on step
        viewModel.currentStepProperty().addListener((obs, oldStep, newStep) -> {
            boolean isLastStep = newStep == WizardStep.REVIEW_SAVE;
            nextBtn.setVisible(!isLastStep);
            nextBtn.setManaged(!isLastStep);
            saveBtn.setVisible(isLastStep);
            saveBtn.setManaged(isLastStep);
        });
        // Initial state
        saveBtn.setVisible(false);
        saveBtn.setManaged(false);
    }

    private void showStep(WizardStep step) {
        stepNameScene.setVisible(false);
        stepNameScene.setManaged(false);
        stepSelectDevices.setVisible(false);
        stepSelectDevices.setManaged(false);
        stepConfigureStates.setVisible(false);
        stepConfigureStates.setManaged(false);
        stepAssignArea.setVisible(false);
        stepAssignArea.setManaged(false);
        stepReview.setVisible(false);
        stepReview.setManaged(false);

        switch (step) {
            case NAME_SCENE -> {
                stepNameScene.setVisible(true);
                stepNameScene.setManaged(true);
            }
            case SELECT_DEVICES -> {
                stepSelectDevices.setVisible(true);
                stepSelectDevices.setManaged(true);
                updateSelectedCount();
            }
            case CONFIGURE_STATES -> {
                stepConfigureStates.setVisible(true);
                stepConfigureStates.setManaged(true);
                buildConfigUI();
            }
            case ASSIGN_AREA -> {
                stepAssignArea.setVisible(true);
                stepAssignArea.setManaged(true);
            }
            case REVIEW_SAVE -> {
                stepReview.setVisible(true);
                stepReview.setManaged(true);
                updateReviewLabels();
            }
        }
    }

    private void updateSelectedCount() {
        int count = viewModel.getSelectedDeviceCount();
        selectedCountLabel.setText("%d device%s selected".formatted(count, count == 1 ? "" : "s"));
    }

    private void updateReviewLabels() {
        reviewSceneName.setText(viewModel.sceneNameProperty().get());
        AreaItem area = viewModel.selectedAreaProperty().get();
        String areaText = area != null ? area.getName() : "Unassigned";
        if (area != null && viewModel.cascadeProperty().get()) {
            areaText += " (cascade)";
        }
        reviewAreaName.setText(areaText);
    }

    /**
     * Builds the state configuration UI dynamically for each selected device.
     */
    private void buildConfigUI() {
        configContainer.getChildren().clear();

        for (DeviceConfigItem config : viewModel.getDeviceConfigs()) {
            VBox deviceBox = new VBox(8);
            deviceBox.getStyleClass().add("device-card");

            Label nameLabel = new Label(config.getDeviceName());
            nameLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
            nameLabel.setAccessibleText("Device: " + config.getDeviceName());
            nameLabel.setAccessibleHelp("Configuration section for " + config.getDeviceName());
            deviceBox.getChildren().add(nameLabel);

            DeviceType type = config.getDeviceType();

            switch (type) {
                case SWITCHED_LIGHT -> {
                    CheckBox onOff = new CheckBox("On");
                    onOff.setAccessibleText("Light on/off toggle for " + config.getDeviceName());
                    onOff.setAccessibleHelp("Check to turn the light on, uncheck to turn it off");
                    onOff.selectedProperty().bindBidirectional(config.onProperty());
                    deviceBox.getChildren().add(onOff);
                }
                case DIMMABLE_LIGHT -> {
                    CheckBox onOff = new CheckBox("On");
                    onOff.setAccessibleText("Light on/off toggle for " + config.getDeviceName());
                    onOff.setAccessibleHelp("Check to turn the light on, uncheck to turn it off");
                    onOff.selectedProperty().bindBidirectional(config.onProperty());

                    Label brightnessLabel = new Label("Brightness:");
                    brightnessLabel.setAccessibleText("Brightness label");
                    brightnessLabel.setAccessibleHelp("Brightness level for the light");
                    Slider brightnessSlider = new Slider(0, 100, config.brightnessProperty().get());
                    brightnessSlider.setAccessibleText("Brightness slider for " + config.getDeviceName());
                    brightnessSlider.setAccessibleHelp("Slide to set brightness from 0 to 100 percent");
                    brightnessSlider.setShowTickLabels(true);
                    brightnessSlider.setShowTickMarks(true);
                    brightnessSlider.setMajorTickUnit(25);
                    brightnessSlider.valueProperty().bindBidirectional(config.brightnessProperty());
                    Label brightnessValue = new Label();
                    brightnessValue.textProperty().bind(
                            config.brightnessProperty().asString("%d%%"));
                    brightnessValue.setAccessibleText("Brightness value display");
                    brightnessValue.setAccessibleHelp("Shows the current brightness percentage");

                    HBox brightnessRow = new HBox(8, brightnessLabel, brightnessSlider, brightnessValue);
                    brightnessRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

                    deviceBox.getChildren().addAll(onOff, brightnessRow);
                }
                case RGBW_LIGHT -> {
                    CheckBox onOff = new CheckBox("On");
                    onOff.setAccessibleText("Light on/off toggle for " + config.getDeviceName());
                    onOff.setAccessibleHelp("Check to turn the light on, uncheck to turn it off");
                    onOff.selectedProperty().bindBidirectional(config.onProperty());

                    Label brightnessLabel = new Label("Brightness:");
                    brightnessLabel.setAccessibleText("Brightness label");
                    brightnessLabel.setAccessibleHelp("Brightness level for the light");
                    Slider brightnessSlider = new Slider(0, 100, config.brightnessProperty().get());
                    brightnessSlider.setAccessibleText("Brightness slider for " + config.getDeviceName());
                    brightnessSlider.setAccessibleHelp("Slide to set brightness from 0 to 100 percent");
                    brightnessSlider.setShowTickLabels(true);
                    brightnessSlider.setShowTickMarks(true);
                    brightnessSlider.setMajorTickUnit(25);
                    brightnessSlider.valueProperty().bindBidirectional(config.brightnessProperty());
                    Label brightnessValue = new Label();
                    brightnessValue.textProperty().bind(
                            config.brightnessProperty().asString("%d%%"));
                    brightnessValue.setAccessibleText("Brightness value display");
                    brightnessValue.setAccessibleHelp("Shows the current brightness percentage");

                    HBox brightnessRow = new HBox(8, brightnessLabel, brightnessSlider, brightnessValue);
                    brightnessRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

                    Label colorLabel = new Label("Color (hex):");
                    colorLabel.setAccessibleText("Color label");
                    colorLabel.setAccessibleHelp("Enter a hex color code for RGBW light");
                    TextField colorField = new TextField();
                    colorField.setAccessibleText("Color input for " + config.getDeviceName());
                    colorField.setAccessibleHelp("Enter a hex color code like #FF8800");
                    colorField.setMaxWidth(150);
                    colorField.textProperty().bindBidirectional(config.colorProperty());

                    HBox colorRow = new HBox(8, colorLabel, colorField);
                    colorRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

                    deviceBox.getChildren().addAll(onOff, brightnessRow, colorRow);
                }
                case FAN -> {
                    CheckBox onOff = new CheckBox("On");
                    onOff.setAccessibleText("Fan on/off toggle for " + config.getDeviceName());
                    onOff.setAccessibleHelp("Check to turn the fan on, uncheck to turn it off");
                    onOff.selectedProperty().bindBidirectional(config.onProperty());

                    Label speedLabel = new Label("Speed:");
                    speedLabel.setAccessibleText("Fan speed label");
                    speedLabel.setAccessibleHelp("Select the fan speed");
                    ComboBox<Integer> speedCombo = new ComboBox<>();
                    speedCombo.setAccessibleText("Fan speed selector for " + config.getDeviceName());
                    speedCombo.setAccessibleHelp("Choose a fan speed from 1 to 4");
                    speedCombo.getItems().addAll(1, 2, 3, 4);
                    speedCombo.setValue(config.fanSpeedProperty().get());
                    speedCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
                        if (newVal != null) {
                            config.fanSpeedProperty().set(newVal);
                        }
                    });

                    HBox speedRow = new HBox(8, speedLabel, speedCombo);
                    speedRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

                    deviceBox.getChildren().addAll(onOff, speedRow);
                }
                case SHADE -> {
                    Label posLabel = new Label("Position:");
                    posLabel.setAccessibleText("Shade position label");
                    posLabel.setAccessibleHelp("Set the shade position percentage");
                    Slider posSlider = new Slider(0, 100, config.shadePositionProperty().get());
                    posSlider.setAccessibleText("Shade position slider for " + config.getDeviceName());
                    posSlider.setAccessibleHelp("Slide to set shade position from 0 percent closed to 100 percent open");
                    posSlider.setShowTickLabels(true);
                    posSlider.setShowTickMarks(true);
                    posSlider.setMajorTickUnit(25);
                    posSlider.valueProperty().bindBidirectional(config.shadePositionProperty());
                    Label posValue = new Label();
                    posValue.textProperty().bind(
                            config.shadePositionProperty().asString("%d%%"));
                    posValue.setAccessibleText("Shade position value display");
                    posValue.setAccessibleHelp("Shows the current shade position percentage");

                    HBox posRow = new HBox(8, posLabel, posSlider, posValue);
                    posRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

                    deviceBox.getChildren().add(posRow);
                }
            }

            configContainer.getChildren().add(deviceBox);
        }
    }

    @FXML
    private void onCancel() {
        if (viewModel.editModeProperty().get()) {
            // Return to list without saving
        }
        // The onSaveComplete callback can be repurposed for navigation back
        viewModel.setOnSaveComplete(null);
        // Navigate back via the cancel callback
        if (cancelCallback != null) {
            cancelCallback.run();
        }
    }

    @FXML
    private void onBack() {
        viewModel.goBack();
    }

    @FXML
    private void onNext() {
        viewModel.goNext();
    }

    @FXML
    private void onSave() {
        viewModel.save();
    }

    private Runnable cancelCallback;

    public void setCancelCallback(Runnable cancelCallback) {
        this.cancelCallback = cancelCallback;
    }
}
