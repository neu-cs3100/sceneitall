package edu.northeastern.cs3100.sceneitall.ui.controller;

import edu.northeastern.cs3100.sceneitall.ui.viewmodel.SceneListViewModel;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.SceneListViewModel.SceneItem;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.util.Callback;

/**
 * Thin FXML controller for the scene list view.
 * Wires FXML bindings to the SceneListViewModel.
 */
public class SceneListController {

    @FXML private TableView<SceneItem> sceneTable;
    @FXML private TableColumn<SceneItem, String> nameColumn;
    @FXML private TableColumn<SceneItem, String> deviceCountColumn;
    @FXML private TableColumn<SceneItem, String> areaColumn;
    @FXML private TableColumn<SceneItem, Void> actionsColumn;
    @FXML private Label statusLabel;
    @FXML private Button newSceneBtn;

    private SceneListViewModel viewModel;

    public void setViewModel(SceneListViewModel viewModel) {
        this.viewModel = viewModel;
        bindViewModel();
    }

    private void bindViewModel() {
        sceneTable.setItems(viewModel.getScenes());
        statusLabel.textProperty().bind(viewModel.statusMessageProperty());

        nameColumn.setCellValueFactory(data -> data.getValue().nameProperty());
        deviceCountColumn.setCellValueFactory(data -> data.getValue().deviceCountProperty());
        areaColumn.setCellValueFactory(data -> data.getValue().areaNameProperty());

        actionsColumn.setCellFactory(createActionsCellFactory());

        viewModel.loadScenes();
    }

    @FXML
    private void onNewScene() {
        if (viewModel != null) {
            viewModel.newScene();
        }
    }

    private Callback<TableColumn<SceneItem, Void>, TableCell<SceneItem, Void>> createActionsCellFactory() {
        return column -> new TableCell<>() {
            private final Button activateBtn = new Button("Activate");
            private final Button editBtn = new Button("Edit");
            private final Button deleteBtn = new Button("Delete");
            private final HBox box = new HBox(8, activateBtn, editBtn, deleteBtn);

            {
                activateBtn.setAccessibleText("Activate scene");
                activateBtn.setAccessibleHelp("Sends commands to activate all devices in this scene");
                editBtn.setAccessibleText("Edit scene");
                editBtn.setAccessibleHelp("Opens the scene builder to edit this scene");
                deleteBtn.setAccessibleText("Delete scene");
                deleteBtn.setAccessibleHelp("Permanently removes this scene");

                activateBtn.setOnAction(e -> {
                    SceneItem item = getTableView().getItems().get(getIndex());
                    viewModel.activateScene(item.getId());
                });

                editBtn.setOnAction(e -> {
                    SceneItem item = getTableView().getItems().get(getIndex());
                    viewModel.editScene(item.getId());
                });

                deleteBtn.setOnAction(e -> {
                    SceneItem item = getTableView().getItems().get(getIndex());
                    Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
                    alert.setTitle("Delete Scene");
                    alert.setHeaderText("Delete '%s'?".formatted(item.getName()));
                    alert.setContentText("This action cannot be undone.");
                    alert.showAndWait().ifPresent(response -> {
                        if (response == ButtonType.OK) {
                            viewModel.deleteScene(item.getId());
                        }
                    });
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        };
    }
}
