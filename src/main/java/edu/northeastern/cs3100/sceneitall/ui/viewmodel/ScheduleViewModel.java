package edu.northeastern.cs3100.sceneitall.ui.viewmodel;

import edu.northeastern.cs3100.sceneitall.domain.model.AutomationRule;
import edu.northeastern.cs3100.sceneitall.domain.service.AutomationService;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.Objects;

/**
 * ViewModel for the Schedule/Automation list view.
 * Exposes an observable list of rules and commands for CRUD operations.
 */
public class ScheduleViewModel {

    private final AutomationService automationService;
    private final ObservableList<AutomationRule> rules = FXCollections.observableArrayList();
    private final StringProperty statusMessage = new SimpleStringProperty("");

    public ScheduleViewModel(AutomationService automationService) {
        this.automationService = Objects.requireNonNull(automationService);
        refresh();
    }

    /** Reload all rules from the service. */
    public void refresh() {
        rules.setAll(automationService.getAllRules());
        statusMessage.set("");
    }

    public ObservableList<AutomationRule> getRules() {
        return rules;
    }

    public StringProperty statusMessageProperty() {
        return statusMessage;
    }

    public String getStatusMessage() {
        return statusMessage.get();
    }

    /** Toggle enabled/disabled state for a rule. */
    public void toggleRule(String ruleId, boolean enabled) {
        Objects.requireNonNull(ruleId);
        try {
            automationService.toggleRule(ruleId, enabled);
            refresh();
            statusMessage.set("Rule %s".formatted(enabled ? "enabled" : "disabled"));
        } catch (Exception e) {
            statusMessage.set("Error toggling rule: " + e.getMessage());
        }
    }

    /** Delete a rule by ID. */
    public void deleteRule(String ruleId) {
        Objects.requireNonNull(ruleId);
        try {
            automationService.deleteRule(ruleId);
            refresh();
            statusMessage.set("Rule deleted");
        } catch (Exception e) {
            statusMessage.set("Error deleting rule: " + e.getMessage());
        }
    }

    /** Create a new rule. */
    public void addRule(AutomationRule rule) {
        Objects.requireNonNull(rule);
        try {
            automationService.createRule(rule);
            refresh();
            statusMessage.set("Rule created");
        } catch (Exception e) {
            statusMessage.set("Error creating rule: " + e.getMessage());
        }
    }
}
