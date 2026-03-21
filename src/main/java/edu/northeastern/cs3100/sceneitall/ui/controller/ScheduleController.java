package edu.northeastern.cs3100.sceneitall.ui.controller;

import edu.northeastern.cs3100.sceneitall.domain.model.AutomationRule;
import edu.northeastern.cs3100.sceneitall.domain.service.AutomationService;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.AutomationRuleEditorViewModel;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.ScheduleViewModel;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Thin FXML controller for the ScheduleView.
 * Wires bindings between FXML elements and ScheduleViewModel.
 */
public class ScheduleController {

    @FXML private VBox rulesContainer;
    @FXML private Button addRuleBtn;
    @FXML private Label statusLabel;

    private ScheduleViewModel viewModel;
    private AutomationService automationService;

    public void setViewModel(ScheduleViewModel viewModel) {
        this.viewModel = viewModel;
        bindViewModel();
    }

    public void setAutomationService(AutomationService automationService) {
        this.automationService = automationService;
    }

    private void bindViewModel() {
        if (viewModel == null) return;

        statusLabel.textProperty().bind(viewModel.statusMessageProperty());

        // Listen for rule list changes and rebuild UI
        viewModel.getRules().addListener((javafx.collections.ListChangeListener<AutomationRule>) change -> {
            rebuildRuleCards();
        });
        rebuildRuleCards();
    }

    private void rebuildRuleCards() {
        rulesContainer.getChildren().clear();

        if (viewModel.getRules().isEmpty()) {
            Label empty = new Label("No automation rules configured. Click '+ Add Rule' to get started.");
            empty.setAccessibleText("No automation rules configured");
            empty.setAccessibleHelp("Use the Add Rule button to create your first automation rule");
            empty.getStyleClass().add("placeholder-text");
            rulesContainer.getChildren().add(empty);
            return;
        }

        for (AutomationRule rule : viewModel.getRules()) {
            rulesContainer.getChildren().add(buildRuleCard(rule));
        }
    }

    private HBox buildRuleCard(AutomationRule rule) {
        HBox card = new HBox(12);
        card.getStyleClass().add("rule-card");
        card.setAccessibleText("Automation rule: " + rule.getName());
        card.setAccessibleHelp(rule.describe());

        // Name and description
        VBox info = new VBox(4);
        Label nameLabel = new Label(rule.getName());
        nameLabel.getStyleClass().add("rule-name");
        nameLabel.setAccessibleText("Rule name: " + rule.getName());
        nameLabel.setAccessibleHelp("Name of this automation rule");

        Label descLabel = new Label(rule.describe());
        descLabel.getStyleClass().add("rule-description");
        descLabel.setAccessibleText("Rule description: " + rule.describe());
        descLabel.setAccessibleHelp("Natural language description of when and what this rule does");

        info.getChildren().addAll(nameLabel, descLabel);
        HBox.setHgrow(info, Priority.ALWAYS);

        // Enable/Disable toggle
        ToggleButton toggleBtn = new ToggleButton(rule.isEnabled() ? "Enabled" : "Disabled");
        toggleBtn.setSelected(rule.isEnabled());
        toggleBtn.getStyleClass().add("toggle-button");
        toggleBtn.setAccessibleText("Toggle rule " + rule.getName() + ": currently " + (rule.isEnabled() ? "enabled" : "disabled"));
        toggleBtn.setAccessibleHelp("Click to " + (rule.isEnabled() ? "disable" : "enable") + " this automation rule");
        toggleBtn.setOnAction(e -> viewModel.toggleRule(rule.getId(), toggleBtn.isSelected()));

        // Edit button
        Button editBtn = new Button("Edit");
        editBtn.getStyleClass().add("secondary-button");
        editBtn.setAccessibleText("Edit rule " + rule.getName());
        editBtn.setAccessibleHelp("Opens the editor to modify this automation rule");
        editBtn.setOnAction(e -> openEditor(rule));

        // Delete button
        Button deleteBtn = new Button("Delete");
        deleteBtn.getStyleClass().add("danger-button");
        deleteBtn.setAccessibleText("Delete rule " + rule.getName());
        deleteBtn.setAccessibleHelp("Permanently removes this automation rule");
        deleteBtn.setOnAction(e -> viewModel.deleteRule(rule.getId()));

        card.getChildren().addAll(info, toggleBtn, editBtn, deleteBtn);
        return card;
    }

    @FXML
    private void onAddRule() {
        openEditor(null);
    }

    private void openEditor(AutomationRule existingRule) {
        if (automationService == null) {
            viewModel.statusMessageProperty().set("Editor not available: service not configured");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/edu/northeastern/cs3100/sceneitall/ui/view/AutomationRuleEditorView.fxml"));
            VBox editorRoot = loader.load();
            AutomationRuleEditorController editorController = loader.getController();

            AutomationRuleEditorViewModel editorVm = new AutomationRuleEditorViewModel(automationService);
            editorController.initWithViewModel(editorVm, existingRule);

            Stage dialog = new Stage();
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setTitle(existingRule == null ? "Add Automation Rule" : "Edit Automation Rule");
            dialog.setScene(new Scene(editorRoot, 500, 600));

            editorController.setDialogStage(dialog);
            dialog.showAndWait();

            // Refresh after dialog closes
            viewModel.refresh();
        } catch (IOException e) {
            viewModel.statusMessageProperty().set("Error opening editor: " + e.getMessage());
        }
    }
}
