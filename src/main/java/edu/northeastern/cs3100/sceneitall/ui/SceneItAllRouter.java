package edu.northeastern.cs3100.sceneitall.ui;

import edu.northeastern.cs3100.sceneitall.SceneItAllApp;
import edu.northeastern.cs3100.sceneitall.config.AppConfig;
import edu.northeastern.cs3100.sceneitall.ui.controller.AreaDashboardController;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.AreaDashboardViewModel;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Navigation manager that loads FXML views into the content area.
 * Manages view lifecycle (creation, caching, disposal).
 */
public class SceneItAllRouter {

    private final StackPane contentArea;
    private final Map<String, Node> viewCache = new HashMap<>();
    private AreaDashboardViewModel dashboardViewModel;
    private String currentRoute;

    public SceneItAllRouter(StackPane contentArea) {
        this.contentArea = contentArea;
    }

    /**
     * Navigate to the named route, loading its FXML into the content area.
     */
    public void navigateTo(String route) {
        if (route.equals(currentRoute)) return;
        currentRoute = route;

        Node view = viewCache.computeIfAbsent(route, this::loadView);
        contentArea.getChildren().clear();
        contentArea.getChildren().add(view);
    }

    private Node loadView(String route) {
        return switch (route) {
            case "dashboard" -> loadDashboard();
            case "scenes" -> loadPlaceholder("Scenes", "Scene Builder - Coming Soon");
            case "devices" -> loadPlaceholder("Devices", "Device Setup & Control - Coming Soon");
            case "automations" -> loadPlaceholder("Automations", "Schedule & Automation - Coming Soon");
            default -> loadPlaceholder("Unknown", "Page not found");
        };
    }

    private Node loadDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/edu/northeastern/cs3100/sceneitall/ui/view/AreaDashboardView.fxml"));
            Node view = loader.load();

            AreaDashboardController controller = loader.getController();
            AppConfig config = SceneItAllApp.getAppConfig();
            dashboardViewModel = new AreaDashboardViewModel(
                    config.deviceService(),
                    config.areaService(),
                    config.sceneService()
            );
            controller.setViewModel(dashboardViewModel);

            return view;
        } catch (IOException e) {
            return loadPlaceholder("Dashboard", "Error loading dashboard: " + e.getMessage());
        }
    }

    private Node loadPlaceholder(String title, String message) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/edu/northeastern/cs3100/sceneitall/ui/view/PlaceholderView.fxml"));
            Node view = loader.load();

            // Find the label and set its text
            Label titleLabel = (Label) view.lookup("#placeholderTitle");
            Label messageLabel = (Label) view.lookup("#placeholderMessage");
            if (titleLabel != null) titleLabel.setText(title);
            if (messageLabel != null) messageLabel.setText(message);

            return view;
        } catch (IOException e) {
            // Fallback if FXML fails to load
            Label fallback = new Label(message);
            fallback.getStyleClass().add("placeholder-text");
            fallback.setAccessibleText(message);
            return fallback;
        }
    }

    /**
     * Get the current route name.
     */
    public String getCurrentRoute() {
        return currentRoute;
    }

    /**
     * Dispose of all cached views and their ViewModels.
     */
    public void dispose() {
        if (dashboardViewModel != null) {
            dashboardViewModel.dispose();
        }
        viewCache.clear();
    }
}
