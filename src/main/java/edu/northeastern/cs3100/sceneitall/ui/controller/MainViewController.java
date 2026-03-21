package edu.northeastern.cs3100.sceneitall.ui.controller;

import edu.northeastern.cs3100.sceneitall.SceneItAllApp;
import edu.northeastern.cs3100.sceneitall.config.AppConfig;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.SceneBuilderViewModel;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.SceneListViewModel;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.io.IOException;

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
        showSceneList();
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

    private void showSceneList() {
        try {
            AppConfig config = SceneItAllApp.getAppConfig();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/edu/northeastern/cs3100/sceneitall/ui/view/SceneListView.fxml"));
            javafx.scene.Parent view = loader.load();

            SceneListController controller = loader.getController();
            SceneListViewModel viewModel = new SceneListViewModel(
                    config.sceneService(), config.areaService());

            viewModel.setOnNewScene(this::showSceneBuilder);
            viewModel.setOnEditScene(this::showSceneBuilderForEdit);

            controller.setViewModel(viewModel);

            contentArea.getChildren().clear();
            contentArea.getChildren().add(view);
        } catch (IOException e) {
            setContent("Scenes", "Error loading scene list: " + e.getMessage());
        }
    }

    private void showSceneBuilder() {
        showSceneBuilderInternal(null);
    }

    private void showSceneBuilderForEdit(String sceneId) {
        showSceneBuilderInternal(sceneId);
    }

    private void showSceneBuilderInternal(String sceneId) {
        try {
            AppConfig config = SceneItAllApp.getAppConfig();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/edu/northeastern/cs3100/sceneitall/ui/view/SceneBuilderView.fxml"));
            javafx.scene.Parent view = loader.load();

            SceneBuilderController controller = loader.getController();
            SceneBuilderViewModel viewModel = new SceneBuilderViewModel(
                    config.sceneService(), config.deviceService(), config.areaService());

            viewModel.setOnSaveComplete(this::showSceneList);
            controller.setCancelCallback(this::showSceneList);
            controller.setViewModel(viewModel);

            if (sceneId != null) {
                viewModel.initEditScene(sceneId);
            } else {
                viewModel.initNewScene();
            }

            contentArea.getChildren().clear();
            contentArea.getChildren().add(view);
        } catch (IOException e) {
            setContent("Scenes", "Error loading scene builder: " + e.getMessage());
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
