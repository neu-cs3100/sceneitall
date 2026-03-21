package edu.northeastern.cs3100.sceneitall.ui.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

/**
 * Thin controller for the main application shell.
 * Handles sidebar navigation and theme toggling.
 */
public class MainViewController {

    @FXML private StackPane contentArea;
    @FXML private Button dashboardBtn;
    @FXML private Button scenesBtn;
    @FXML private Button devicesBtn;
    @FXML private Button automationsBtn;
    @FXML private Button themeToggleBtn;

    @FXML
    private void initialize() {
        // Default to dashboard on startup
        showDashboard();
    }

    @FXML
    private void showDashboard() {
        setContent("Dashboard", "Area Dashboard — coming soon");
    }

    @FXML
    private void showScenes() {
        setContent("Scenes", "Scene Builder — coming soon");
    }

    @FXML
    private void showDevices() {
        setContent("Devices", "Device Setup & Control — coming soon");
    }

    @FXML
    private void showAutomations() {
        setContent("Automations", "Schedule & Automation — coming soon");
    }

    @FXML
    private void toggleTheme() {
        var scene = contentArea.getScene();
        if (scene == null) return;

        var stylesheets = scene.getStylesheets();
        boolean isDark = stylesheets.stream().anyMatch(s -> s.contains("dark-theme"));

        stylesheets.removeIf(s -> s.contains("light-theme") || s.contains("dark-theme"));

        String newTheme = isDark ? "light-theme" : "dark-theme";
        var resource = getClass().getResource(
                "/edu/northeastern/cs3100/sceneitall/css/%s.css".formatted(newTheme));
        if (resource != null) {
            stylesheets.addFirst(resource.toExternalForm());
        }
    }

    private void setContent(String title, String placeholder) {
        contentArea.getChildren().clear();
        var label = new Label(placeholder);
        label.setStyle("-fx-font-size: 18px; -fx-text-fill: #888;");
        label.setAccessibleText(placeholder);
        contentArea.getChildren().add(label);
    }
}
