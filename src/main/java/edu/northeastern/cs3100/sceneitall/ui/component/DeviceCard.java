package edu.northeastern.cs3100.sceneitall.ui.component;

import edu.northeastern.cs3100.sceneitall.domain.model.DeviceType;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.AreaDashboardViewModel.DeviceViewModel;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

/**
 * Reusable custom component that displays a single device as a card.
 * Shows device icon, name, current state, and a quick-toggle button.
 * Different visual treatment for Light, Fan, and Shade devices.
 */
public class DeviceCard extends VBox {

    private final Label iconLabel;
    private final Label nameLabel;
    private final Label stateLabel;
    private final Button toggleButton;
    private final DeviceViewModel viewModel;

    public DeviceCard(DeviceViewModel viewModel, Consumer<String> onToggle) {
        this.viewModel = viewModel;

        getStyleClass().add("device-card");
        setSpacing(8);
        setPadding(new Insets(12));
        setPrefWidth(200);
        setMinWidth(180);
        setMaxWidth(240);

        // Apply device-type-specific style class
        applyDeviceTypeStyle(viewModel.getDeviceType());

        // Icon
        iconLabel = new Label();
        iconLabel.getStyleClass().add("device-icon");
        iconLabel.textProperty().bind(viewModel.iconProperty());
        iconLabel.setAccessibleText(getDeviceTypeLabel(viewModel.getDeviceType()));

        // Name
        nameLabel = new Label();
        nameLabel.getStyleClass().add("device-name");
        nameLabel.textProperty().bind(viewModel.nameProperty());
        nameLabel.setWrapText(true);

        // State description
        stateLabel = new Label();
        stateLabel.getStyleClass().add("device-state");
        stateLabel.textProperty().bind(viewModel.stateDescriptionProperty());

        // Header row: icon + name
        VBox textBox = new VBox(2);
        textBox.getChildren().addAll(nameLabel, stateLabel);
        HBox.setHgrow(textBox, Priority.ALWAYS);

        HBox headerRow = new HBox(8);
        headerRow.setAlignment(Pos.CENTER_LEFT);
        headerRow.getChildren().addAll(iconLabel, textBox);

        // Toggle button
        toggleButton = new Button();
        toggleButton.getStyleClass().add("device-toggle");
        toggleButton.setMaxWidth(Double.MAX_VALUE);
        toggleButton.setOnAction(_ -> onToggle.accept(viewModel.getDeviceId()));

        // Bind toggle button text and style to on/off state
        viewModel.onProperty().addListener((_, _, isOn) -> updateToggleState(isOn));
        updateToggleState(viewModel.isOn());

        // Accessibility
        setAccessibleText(viewModel.getName() + ", " + getDeviceTypeLabel(viewModel.getDeviceType())
                + ", " + viewModel.getStateDescription());
        toggleButton.setAccessibleText("Toggle " + viewModel.getName());
        toggleButton.setAccessibleHelp("Turns " + viewModel.getName() + " on or off");

        // Update accessible text when state changes
        viewModel.stateDescriptionProperty().addListener((_, _, newDesc) -> {
            setAccessibleText(viewModel.getName() + ", " + getDeviceTypeLabel(viewModel.getDeviceType())
                    + ", " + newDesc);
        });

        getChildren().addAll(headerRow, toggleButton);
    }

    private void updateToggleState(boolean isOn) {
        toggleButton.setText(isOn ? "Turn Off" : "Turn On");
        getStyleClass().removeAll("device-on", "device-off");
        getStyleClass().add(isOn ? "device-on" : "device-off");
    }

    private void applyDeviceTypeStyle(DeviceType type) {
        String styleClass = switch (type) {
            case SWITCHED_LIGHT, DIMMABLE_LIGHT, RGBW_LIGHT -> "device-card-light";
            case FAN -> "device-card-fan";
            case SHADE -> "device-card-shade";
        };
        getStyleClass().add(styleClass);
    }

    private String getDeviceTypeLabel(DeviceType type) {
        return switch (type) {
            case SWITCHED_LIGHT -> "Switched Light";
            case DIMMABLE_LIGHT -> "Dimmable Light";
            case RGBW_LIGHT -> "RGBW Light";
            case FAN -> "Fan";
            case SHADE -> "Shade";
        };
    }

    public DeviceViewModel getViewModel() {
        return viewModel;
    }
}
