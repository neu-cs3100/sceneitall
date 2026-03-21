package edu.northeastern.cs3100.sceneitall.ui.controller;

import edu.northeastern.cs3100.sceneitall.domain.model.AutomationRule;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.AutomationRuleEditorViewModel;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.AutomationRuleEditorViewModel.ActionType;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.AutomationRuleEditorViewModel.GeofenceEventType;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.AutomationRuleEditorViewModel.TriggerType;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Thin FXML controller for the AutomationRuleEditorView.
 * Wires bindings between FXML elements and AutomationRuleEditorViewModel.
 */
public class AutomationRuleEditorController {

    @FXML private TextField ruleNameField;
    @FXML private ComboBox<TriggerType> triggerTypeCombo;
    @FXML private VBox timeOptions;
    @FXML private Spinner<Integer> hourSpinner;
    @FXML private Spinner<Integer> minuteSpinner;
    @FXML private CheckBox monCheck;
    @FXML private CheckBox tueCheck;
    @FXML private CheckBox wedCheck;
    @FXML private CheckBox thuCheck;
    @FXML private CheckBox friCheck;
    @FXML private CheckBox satCheck;
    @FXML private CheckBox sunCheck;
    @FXML private VBox sunOptions;
    @FXML private Spinner<Integer> offsetSpinner;
    @FXML private VBox geofenceOptions;
    @FXML private RadioButton arriveRadio;
    @FXML private RadioButton leaveRadio;
    @FXML private ComboBox<ActionType> actionTypeCombo;
    @FXML private VBox sceneOptions;
    @FXML private ComboBox<String> sceneCombo;
    @FXML private ComboBox<String> sceneAreaCombo;
    @FXML private CheckBox cascadeCheck;
    @FXML private VBox deviceOptions;
    @FXML private ComboBox<String> deviceCombo;
    @FXML private VBox areaOptions;
    @FXML private ComboBox<String> areaCombo;
    @FXML private Label previewLabel;
    @FXML private Label statusLabel;
    @FXML private Button deleteBtn;
    @FXML private Button cancelBtn;
    @FXML private Button saveBtn;

    private AutomationRuleEditorViewModel viewModel;
    private Stage dialogStage;

    @FXML
    private void initialize() {
        // Set up spinners
        hourSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 23, 18));
        minuteSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 59, 0));
        offsetSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(-60, 60, 0));

        // Set up combos
        triggerTypeCombo.getItems().addAll(TriggerType.values());
        actionTypeCombo.getItems().addAll(ActionType.values());

        // Geofence radio group
        ToggleGroup geofenceGroup = new ToggleGroup();
        arriveRadio.setToggleGroup(geofenceGroup);
        leaveRadio.setToggleGroup(geofenceGroup);
        arriveRadio.setSelected(true);
    }

    /**
     * Initialize with a pre-built ViewModel and optionally an existing rule to edit.
     */
    public void initWithViewModel(AutomationRuleEditorViewModel vm, AutomationRule existingRule) {
        this.viewModel = vm;

        if (existingRule != null) {
            viewModel.loadRule(existingRule);
            deleteBtn.setVisible(true);
            deleteBtn.setManaged(true);
        } else {
            deleteBtn.setVisible(false);
            deleteBtn.setManaged(false);
        }

        bindViewModel();
    }

    private void bindViewModel() {
        // Bind rule name
        ruleNameField.textProperty().bindBidirectional(viewModel.ruleNameProperty());

        // Bind trigger type
        triggerTypeCombo.valueProperty().bindBidirectional(viewModel.triggerTypeProperty());
        triggerTypeCombo.valueProperty().addListener((obs, oldVal, newVal) -> updateTriggerVisibility(newVal));
        updateTriggerVisibility(viewModel.triggerTypeProperty().get());

        // Bind time trigger spinners
        hourSpinner.getValueFactory().setValue(viewModel.triggerHourProperty().get());
        minuteSpinner.getValueFactory().setValue(viewModel.triggerMinuteProperty().get());
        hourSpinner.getValueFactory().valueProperty().addListener((obs, oldVal, newVal) ->
                viewModel.triggerHourProperty().set(newVal));
        minuteSpinner.getValueFactory().valueProperty().addListener((obs, oldVal, newVal) ->
                viewModel.triggerMinuteProperty().set(newVal));

        // Bind day-of-week checkboxes
        monCheck.selectedProperty().bindBidirectional(viewModel.mondayProperty());
        tueCheck.selectedProperty().bindBidirectional(viewModel.tuesdayProperty());
        wedCheck.selectedProperty().bindBidirectional(viewModel.wednesdayProperty());
        thuCheck.selectedProperty().bindBidirectional(viewModel.thursdayProperty());
        friCheck.selectedProperty().bindBidirectional(viewModel.fridayProperty());
        satCheck.selectedProperty().bindBidirectional(viewModel.saturdayProperty());
        sunCheck.selectedProperty().bindBidirectional(viewModel.sundayProperty());

        // Bind offset spinner
        offsetSpinner.getValueFactory().setValue(viewModel.sunOffsetProperty().get());
        offsetSpinner.getValueFactory().valueProperty().addListener((obs, oldVal, newVal) ->
                viewModel.sunOffsetProperty().set(newVal));

        // Bind geofence radios
        arriveRadio.setSelected(viewModel.geofenceEventProperty().get() == GeofenceEventType.ARRIVE);
        leaveRadio.setSelected(viewModel.geofenceEventProperty().get() == GeofenceEventType.LEAVE);
        arriveRadio.selectedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal) viewModel.geofenceEventProperty().set(GeofenceEventType.ARRIVE);
        });
        leaveRadio.selectedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal) viewModel.geofenceEventProperty().set(GeofenceEventType.LEAVE);
        });

        // Bind action type
        actionTypeCombo.valueProperty().bindBidirectional(viewModel.actionTypeProperty());
        actionTypeCombo.valueProperty().addListener((obs, oldVal, newVal) -> updateActionVisibility(newVal));
        updateActionVisibility(viewModel.actionTypeProperty().get());

        // Bind action-specific fields
        cascadeCheck.selectedProperty().bindBidirectional(viewModel.cascadeSceneProperty());

        // Bind preview and status
        previewLabel.textProperty().bind(viewModel.previewDescriptionProperty());
        statusLabel.textProperty().bind(viewModel.statusMessageProperty());

        // Close dialog on successful save
        viewModel.savedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal && dialogStage != null) {
                dialogStage.close();
            }
        });
    }

    private void updateTriggerVisibility(TriggerType type) {
        if (type == null) return;
        timeOptions.setVisible(type == TriggerType.TIME_BASED);
        timeOptions.setManaged(type == TriggerType.TIME_BASED);
        sunOptions.setVisible(type == TriggerType.SUNSET || type == TriggerType.SUNRISE);
        sunOptions.setManaged(type == TriggerType.SUNSET || type == TriggerType.SUNRISE);
        geofenceOptions.setVisible(type == TriggerType.GEOFENCING);
        geofenceOptions.setManaged(type == TriggerType.GEOFENCING);
    }

    private void updateActionVisibility(ActionType type) {
        if (type == null) return;
        sceneOptions.setVisible(type == ActionType.ACTIVATE_SCENE);
        sceneOptions.setManaged(type == ActionType.ACTIVATE_SCENE);
        deviceOptions.setVisible(type == ActionType.CONTROL_DEVICE);
        deviceOptions.setManaged(type == ActionType.CONTROL_DEVICE);
        areaOptions.setVisible(type == ActionType.TURN_OFF_AREA);
        areaOptions.setManaged(type == ActionType.TURN_OFF_AREA);
    }

    public void setDialogStage(Stage stage) {
        this.dialogStage = stage;
    }

    @FXML
    private void onSave() {
        viewModel.save();
    }

    @FXML
    private void onCancel() {
        if (dialogStage != null) {
            dialogStage.close();
        }
    }

    @FXML
    private void onDelete() {
        viewModel.delete();
    }
}
