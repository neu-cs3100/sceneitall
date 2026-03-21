package edu.northeastern.cs3100.sceneitall.ui.controller;

import edu.northeastern.cs3100.sceneitall.domain.model.Scene;
import edu.northeastern.cs3100.sceneitall.ui.component.DeviceCard;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.AreaDashboardViewModel;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.AreaDashboardViewModel.BreadcrumbItem;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.AreaDashboardViewModel.ChildAreaItem;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.AreaDashboardViewModel.DeviceViewModel;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Thin FXML controller for the Area Dashboard view.
 * Binds FXML elements to AreaDashboardViewModel properties -- nothing more.
 */
public class AreaDashboardController {

    @FXML private HBox breadcrumbBar;
    @FXML private FlowPane deviceFlowPane;
    @FXML private FlowPane childAreaPane;
    @FXML private ComboBox<Scene> sceneComboBox;
    @FXML private Button applySceneBtn;
    @FXML private Label statusLabel;
    @FXML private Label areaNameLabel;
    @FXML private VBox childAreaSection;

    private AreaDashboardViewModel viewModel;

    public void setViewModel(AreaDashboardViewModel viewModel) {
        this.viewModel = viewModel;
        bindAll();
    }

    private void bindAll() {
        // Area name
        areaNameLabel.textProperty().bind(viewModel.currentAreaNameProperty());

        // Status
        statusLabel.textProperty().bind(viewModel.statusMessageProperty());

        // Breadcrumbs
        rebuildBreadcrumbs();
        viewModel.getBreadcrumbs().addListener((ListChangeListener<BreadcrumbItem>) _ -> rebuildBreadcrumbs());

        // Devices
        rebuildDeviceCards();
        viewModel.getDevices().addListener((ListChangeListener<DeviceViewModel>) _ -> rebuildDeviceCards());

        // Child areas
        rebuildChildAreas();
        viewModel.getChildAreas().addListener((ListChangeListener<ChildAreaItem>) _ -> rebuildChildAreas());

        // Scenes combo
        sceneComboBox.setItems(viewModel.getAvailableScenes());
        sceneComboBox.setCellFactory(_ -> new ListCell<>() {
            @Override
            protected void updateItem(Scene item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.getName());
            }
        });
        sceneComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Scene item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "Select a scene..." : item.getName());
            }
        });

        applySceneBtn.setOnAction(_ -> {
            Scene selected = sceneComboBox.getValue();
            if (selected != null) {
                viewModel.activateScene(selected.getId());
            }
        });
    }

    private void rebuildBreadcrumbs() {
        breadcrumbBar.getChildren().clear();
        var items = viewModel.getBreadcrumbs();
        for (int i = 0; i < items.size(); i++) {
            BreadcrumbItem item = items.get(i);
            if (i > 0) {
                Label sep = new Label(" > ");
                sep.getStyleClass().add("breadcrumb-separator");
                breadcrumbBar.getChildren().add(sep);
            }
            if (i < items.size() - 1) {
                // Clickable link
                Hyperlink link = new Hyperlink(item.name());
                link.getStyleClass().add("breadcrumb-link");
                link.setAccessibleText("Navigate to " + item.name());
                link.setAccessibleHelp("Click to navigate to the " + item.name() + " area");
                link.setOnAction(_ -> viewModel.navigateToArea(item.areaId()));
                breadcrumbBar.getChildren().add(link);
            } else {
                // Current area (not clickable)
                Label current = new Label(item.name());
                current.getStyleClass().add("breadcrumb-current");
                current.setAccessibleText("Current area: " + item.name());
                breadcrumbBar.getChildren().add(current);
            }
        }
    }

    private void rebuildDeviceCards() {
        deviceFlowPane.getChildren().clear();
        for (DeviceViewModel dvm : viewModel.getDevices()) {
            DeviceCard card = new DeviceCard(dvm, viewModel::toggleDevice);
            deviceFlowPane.getChildren().add(card);
        }
    }

    private void rebuildChildAreas() {
        childAreaPane.getChildren().clear();
        var items = viewModel.getChildAreas();
        childAreaSection.setVisible(!items.isEmpty());
        childAreaSection.setManaged(!items.isEmpty());

        for (ChildAreaItem item : items) {
            VBox tile = new VBox(4);
            tile.getStyleClass().add("area-tile");
            tile.setPadding(new Insets(12));
            tile.setPrefWidth(160);
            tile.setAlignment(Pos.CENTER_LEFT);

            Label nameLabel = new Label(item.name());
            nameLabel.getStyleClass().add("area-tile-name");

            String detail = item.deviceCount() + " device" + (item.deviceCount() != 1 ? "s" : "");
            if (item.childCount() > 0) {
                detail += ", " + item.childCount() + " area" + (item.childCount() != 1 ? "s" : "");
            }
            Label detailLabel = new Label(detail);
            detailLabel.getStyleClass().add("area-tile-detail");

            tile.getChildren().addAll(nameLabel, detailLabel);

            tile.setOnMouseClicked(_ -> viewModel.navigateToArea(item.areaId()));
            tile.setAccessibleText("Navigate to " + item.name() + ". " + detail);
            tile.setAccessibleHelp("Click to browse devices in " + item.name());

            // Keyboard accessibility
            tile.setFocusTraversable(true);
            tile.setOnKeyPressed(event -> {
                if (event.getCode() == javafx.scene.input.KeyCode.ENTER
                        || event.getCode() == javafx.scene.input.KeyCode.SPACE) {
                    viewModel.navigateToArea(item.areaId());
                }
            });

            childAreaPane.getChildren().add(tile);
        }
    }
}
