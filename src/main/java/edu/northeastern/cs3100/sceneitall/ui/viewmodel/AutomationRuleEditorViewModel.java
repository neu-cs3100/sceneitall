package edu.northeastern.cs3100.sceneitall.ui.viewmodel;

import edu.northeastern.cs3100.sceneitall.domain.model.AutomationAction;
import edu.northeastern.cs3100.sceneitall.domain.model.AutomationRule;
import edu.northeastern.cs3100.sceneitall.domain.model.DeviceState;
import edu.northeastern.cs3100.sceneitall.domain.model.LightState;
import edu.northeastern.cs3100.sceneitall.domain.model.Trigger;
import edu.northeastern.cs3100.sceneitall.domain.service.AutomationService;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * ViewModel for the automation rule editor dialog.
 * All properties are JavaFX properties for binding; no javafx.scene imports.
 */
public class AutomationRuleEditorViewModel {

    public enum TriggerType { TIME_BASED, SUNSET, SUNRISE, GEOFENCING }
    public enum ActionType { ACTIVATE_SCENE, CONTROL_DEVICE, TURN_OFF_AREA }
    public enum GeofenceEventType { ARRIVE, LEAVE }

    private final AutomationService automationService;

    // Rule identity
    private String ruleId;
    private final StringProperty ruleName = new SimpleStringProperty("");
    private final BooleanProperty editingExisting = new SimpleBooleanProperty(false);

    // Trigger properties
    private final ObjectProperty<TriggerType> triggerType = new SimpleObjectProperty<>(TriggerType.TIME_BASED);
    private final IntegerProperty triggerHour = new SimpleIntegerProperty(18);
    private final IntegerProperty triggerMinute = new SimpleIntegerProperty(0);
    private final BooleanProperty monday = new SimpleBooleanProperty(true);
    private final BooleanProperty tuesday = new SimpleBooleanProperty(true);
    private final BooleanProperty wednesday = new SimpleBooleanProperty(true);
    private final BooleanProperty thursday = new SimpleBooleanProperty(true);
    private final BooleanProperty friday = new SimpleBooleanProperty(true);
    private final BooleanProperty saturday = new SimpleBooleanProperty(true);
    private final BooleanProperty sunday = new SimpleBooleanProperty(true);
    private final IntegerProperty sunOffset = new SimpleIntegerProperty(0);
    private final ObjectProperty<GeofenceEventType> geofenceEvent = new SimpleObjectProperty<>(GeofenceEventType.ARRIVE);

    // Action properties
    private final ObjectProperty<ActionType> actionType = new SimpleObjectProperty<>(ActionType.ACTIVATE_SCENE);
    private final StringProperty selectedSceneId = new SimpleStringProperty("");
    private final StringProperty selectedAreaId = new SimpleStringProperty("");
    private final BooleanProperty cascadeScene = new SimpleBooleanProperty(false);
    private final StringProperty selectedDeviceId = new SimpleStringProperty("");

    // Preview
    private final StringProperty previewDescription = new SimpleStringProperty("");

    // Status
    private final StringProperty statusMessage = new SimpleStringProperty("");
    private final BooleanProperty saved = new SimpleBooleanProperty(false);

    public AutomationRuleEditorViewModel(AutomationService automationService) {
        this.automationService = Objects.requireNonNull(automationService);

        // Set up live preview updates
        triggerType.addListener((obs, oldVal, newVal) -> updatePreview());
        triggerHour.addListener((obs, oldVal, newVal) -> updatePreview());
        triggerMinute.addListener((obs, oldVal, newVal) -> updatePreview());
        monday.addListener((obs, oldVal, newVal) -> updatePreview());
        tuesday.addListener((obs, oldVal, newVal) -> updatePreview());
        wednesday.addListener((obs, oldVal, newVal) -> updatePreview());
        thursday.addListener((obs, oldVal, newVal) -> updatePreview());
        friday.addListener((obs, oldVal, newVal) -> updatePreview());
        saturday.addListener((obs, oldVal, newVal) -> updatePreview());
        sunday.addListener((obs, oldVal, newVal) -> updatePreview());
        sunOffset.addListener((obs, oldVal, newVal) -> updatePreview());
        geofenceEvent.addListener((obs, oldVal, newVal) -> updatePreview());
        actionType.addListener((obs, oldVal, newVal) -> updatePreview());
        selectedSceneId.addListener((obs, oldVal, newVal) -> updatePreview());
        selectedAreaId.addListener((obs, oldVal, newVal) -> updatePreview());
        cascadeScene.addListener((obs, oldVal, newVal) -> updatePreview());
        selectedDeviceId.addListener((obs, oldVal, newVal) -> updatePreview());

        updatePreview();
    }

    /** Load an existing rule for editing. */
    public void loadRule(AutomationRule rule) {
        Objects.requireNonNull(rule);
        this.ruleId = rule.getId();
        this.editingExisting.set(true);
        this.ruleName.set(rule.getName());

        // Load trigger
        switch (rule.getTrigger()) {
            case Trigger.TimeTrigger t -> {
                triggerType.set(TriggerType.TIME_BASED);
                triggerHour.set(t.time().getHour());
                triggerMinute.set(t.time().getMinute());
                monday.set(t.days().contains(DayOfWeek.MONDAY));
                tuesday.set(t.days().contains(DayOfWeek.TUESDAY));
                wednesday.set(t.days().contains(DayOfWeek.WEDNESDAY));
                thursday.set(t.days().contains(DayOfWeek.THURSDAY));
                friday.set(t.days().contains(DayOfWeek.FRIDAY));
                saturday.set(t.days().contains(DayOfWeek.SATURDAY));
                sunday.set(t.days().contains(DayOfWeek.SUNDAY));
            }
            case Trigger.SunsetTrigger t -> {
                triggerType.set(TriggerType.SUNSET);
                sunOffset.set((int) t.offset().toMinutes());
            }
            case Trigger.SunriseTrigger t -> {
                triggerType.set(TriggerType.SUNRISE);
                sunOffset.set((int) t.offset().toMinutes());
            }
            case Trigger.GeofenceTrigger t -> {
                triggerType.set(TriggerType.GEOFENCING);
                geofenceEvent.set(t.event() == Trigger.GeofenceTrigger.GeofenceEvent.ARRIVE
                        ? GeofenceEventType.ARRIVE : GeofenceEventType.LEAVE);
            }
        }

        // Load action
        switch (rule.getAction()) {
            case AutomationAction.ActivateScene a -> {
                actionType.set(ActionType.ACTIVATE_SCENE);
                selectedSceneId.set(a.sceneId());
                selectedAreaId.set(a.areaId() != null ? a.areaId() : "");
                cascadeScene.set(a.cascade());
            }
            case AutomationAction.ControlDevice a -> {
                actionType.set(ActionType.CONTROL_DEVICE);
                selectedDeviceId.set(a.deviceId());
            }
            case AutomationAction.TurnOffArea a -> {
                actionType.set(ActionType.TURN_OFF_AREA);
                selectedAreaId.set(a.areaId());
            }
        }

        updatePreview();
    }

    /** Build the trigger from current property values. */
    public Trigger buildTrigger() {
        return switch (triggerType.get()) {
            case TIME_BASED -> {
                Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
                if (monday.get()) days.add(DayOfWeek.MONDAY);
                if (tuesday.get()) days.add(DayOfWeek.TUESDAY);
                if (wednesday.get()) days.add(DayOfWeek.WEDNESDAY);
                if (thursday.get()) days.add(DayOfWeek.THURSDAY);
                if (friday.get()) days.add(DayOfWeek.FRIDAY);
                if (saturday.get()) days.add(DayOfWeek.SATURDAY);
                if (sunday.get()) days.add(DayOfWeek.SUNDAY);
                if (days.isEmpty()) {
                    days = EnumSet.allOf(DayOfWeek.class);
                }
                yield new Trigger.TimeTrigger(
                        LocalTime.of(triggerHour.get(), triggerMinute.get()), days);
            }
            case SUNSET -> new Trigger.SunsetTrigger(Duration.ofMinutes(sunOffset.get()));
            case SUNRISE -> new Trigger.SunriseTrigger(Duration.ofMinutes(sunOffset.get()));
            case GEOFENCING -> new Trigger.GeofenceTrigger(
                    geofenceEvent.get() == GeofenceEventType.ARRIVE
                            ? Trigger.GeofenceTrigger.GeofenceEvent.ARRIVE
                            : Trigger.GeofenceTrigger.GeofenceEvent.LEAVE);
        };
    }

    /** Build the action from current property values. */
    public AutomationAction buildAction() {
        return switch (actionType.get()) {
            case ACTIVATE_SCENE -> new AutomationAction.ActivateScene(
                    selectedSceneId.get().isEmpty() ? "default" : selectedSceneId.get(),
                    selectedAreaId.get().isEmpty() ? null : selectedAreaId.get(),
                    cascadeScene.get());
            case CONTROL_DEVICE -> new AutomationAction.ControlDevice(
                    selectedDeviceId.get().isEmpty() ? "unknown" : selectedDeviceId.get(),
                    LightState.switched(false));
            case TURN_OFF_AREA -> new AutomationAction.TurnOffArea(
                    selectedAreaId.get().isEmpty() ? "home" : selectedAreaId.get());
        };
    }

    /** Build and save the rule (create or update). */
    public void save() {
        String name = ruleName.get().trim();
        if (name.isEmpty()) {
            statusMessage.set("Rule name is required");
            return;
        }

        try {
            Trigger trigger = buildTrigger();
            AutomationAction action = buildAction();

            if (editingExisting.get() && ruleId != null) {
                AutomationRule rule = new AutomationRule(ruleId, name, trigger, action);
                automationService.updateRule(rule);
                statusMessage.set("Rule updated");
            } else {
                String id = "rule-" + UUID.randomUUID().toString().substring(0, 8);
                AutomationRule rule = new AutomationRule(id, name, trigger, action);
                automationService.createRule(rule);
                statusMessage.set("Rule created");
            }
            saved.set(true);
        } catch (Exception e) {
            statusMessage.set("Error saving: " + e.getMessage());
        }
    }

    /** Delete the current rule being edited. */
    public void delete() {
        if (ruleId == null) {
            statusMessage.set("No rule to delete");
            return;
        }
        try {
            automationService.deleteRule(ruleId);
            statusMessage.set("Rule deleted");
            saved.set(true);
        } catch (Exception e) {
            statusMessage.set("Error deleting: " + e.getMessage());
        }
    }

    /** Update the preview description based on current property state. */
    private void updatePreview() {
        try {
            Trigger trigger = buildTrigger();
            AutomationAction action = buildAction();
            AutomationRule temp = new AutomationRule("preview", "preview", trigger, action);
            previewDescription.set(temp.describe());
        } catch (Exception e) {
            previewDescription.set("(configure trigger and action)");
        }
    }

    // --- Property accessors ---

    public StringProperty ruleNameProperty() { return ruleName; }
    public BooleanProperty editingExistingProperty() { return editingExisting; }
    public ObjectProperty<TriggerType> triggerTypeProperty() { return triggerType; }
    public IntegerProperty triggerHourProperty() { return triggerHour; }
    public IntegerProperty triggerMinuteProperty() { return triggerMinute; }
    public BooleanProperty mondayProperty() { return monday; }
    public BooleanProperty tuesdayProperty() { return tuesday; }
    public BooleanProperty wednesdayProperty() { return wednesday; }
    public BooleanProperty thursdayProperty() { return thursday; }
    public BooleanProperty fridayProperty() { return friday; }
    public BooleanProperty saturdayProperty() { return saturday; }
    public BooleanProperty sundayProperty() { return sunday; }
    public IntegerProperty sunOffsetProperty() { return sunOffset; }
    public ObjectProperty<GeofenceEventType> geofenceEventProperty() { return geofenceEvent; }
    public ObjectProperty<ActionType> actionTypeProperty() { return actionType; }
    public StringProperty selectedSceneIdProperty() { return selectedSceneId; }
    public StringProperty selectedAreaIdProperty() { return selectedAreaId; }
    public BooleanProperty cascadeSceneProperty() { return cascadeScene; }
    public StringProperty selectedDeviceIdProperty() { return selectedDeviceId; }
    public StringProperty previewDescriptionProperty() { return previewDescription; }
    public StringProperty statusMessageProperty() { return statusMessage; }
    public BooleanProperty savedProperty() { return saved; }
}
