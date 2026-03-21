package edu.northeastern.cs3100.sceneitall.ui.controller;

import edu.northeastern.cs3100.sceneitall.ui.SceneItAllRouter;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.util.List;

/**
 * Thin controller for the main application shell.
 * Handles sidebar navigation and theme toggling.
 * Delegates view loading to SceneItAllRouter.
 */
public class MainViewController {

    @FXML private StackPane contentArea;
    @FXML private Button dashboardBtn;
    @FXML private Button scenesBtn;
    @FXML private Button devicesBtn;
    @FXML private Button automationsBtn;
    @FXML private Button themeToggleBtn;
    @FXML private Label themeIcon;

    private SceneItAllRouter router;
    private List<Button> navButtons;

    @FXML
    private void initialize() {
        router = new SceneItAllRouter(contentArea);
        navButtons = List.of(dashboardBtn, scenesBtn, devicesBtn, automationsBtn);

        // Default to dashboard on startup
        showDashboard();
    }

    @FXML
    private void showDashboard() {
        navigateTo("dashboard", dashboardBtn);
    }

    @FXML
    private void showScenes() {
        navigateTo("scenes", scenesBtn);
    }

    @FXML
    private void showDevices() {
        navigateTo("devices", devicesBtn);
    }

    @FXML
    private void showAutomations() {
        navigateTo("automations", automationsBtn);
    }

    private void navigateTo(String route, Button activeButton) {
        router.navigateTo(route);

        // Update active nav highlight
        for (Button btn : navButtons) {
            btn.getStyleClass().remove("nav-active");
        }
        if (!activeButton.getStyleClass().contains("nav-active")) {
            activeButton.getStyleClass().add("nav-active");
        }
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

        // Update theme icon
        if (themeIcon != null) {
            themeIcon.setText(isDark ? "\uD83C\uDF19" : "\u2600\uFE0F");
        }
    }
}
