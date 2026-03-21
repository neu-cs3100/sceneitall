package net.sceneitall.adapter.simulator;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import net.sceneitall.domain.model.*;
import net.sceneitall.domain.port.DeviceStateListener;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A JavaFX GUI window for the IoT device simulator.
 * <p>
 * Displays all simulated devices in a table with their current state,
 * provides controls for manual state changes (simulating physical device
 * interaction), and shows a scrolling log of all state changes.
 * <p>
 * This opens as a separate Stage alongside the main application window.
 */
public class SimulatorGui {

    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("HH:mm:ss.SSS").withZone(ZoneId.systemDefault());

    private final SimulatorDeviceGateway gateway;
    private final Stage stage;

    // Device table
    private final ObservableList<DeviceRow> deviceRows = FXCollections.observableArrayList();
    private final Map<String, DeviceRow> deviceRowMap = new LinkedHashMap<>();
    private TableView<DeviceRow> deviceTable;

    // Control area
    private VBox controlPanel;

    // Log area
    private final ObservableList<String> logItems = FXCollections.observableArrayList();
    private ListView<String> logListView;

    // Listeners to unregister on close
    private DeviceStateListener stateListener;
    private Consumer<DeviceStateLog> logListener;

    public SimulatorGui(SimulatorDeviceGateway gateway) {
        this.gateway = gateway;
        this.stage = new Stage();
        buildUI();
        registerListeners();
        populateInitialData();
    }

    /**
     * Shows the simulator window.
     */
    public void show() {
        stage.show();
    }

    // ── UI Construction ───────────────────────────────────────────────────

    private void buildUI() {
        stage.setTitle("SceneItAll - Device Simulator");

        // Device table
        deviceTable = createDeviceTable();
        deviceTable.setAccessibleText("Simulated devices table");

        // Control panel (right side, changes based on selection)
        controlPanel = new VBox(10);
        controlPanel.setPadding(new Insets(10));
        controlPanel.setPrefWidth(300);
        controlPanel.setAlignment(Pos.TOP_LEFT);
        Label controlLabel = new Label("Select a device to control it");
        controlLabel.setAccessibleText("Device control instructions");
        controlPanel.getChildren().add(controlLabel);

        // Wire selection listener
        deviceTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldVal, newVal) -> updateControlPanel(newVal));

        // Top: table + controls side by side
        HBox topPane = new HBox(10, deviceTable, controlPanel);
        HBox.setHgrow(deviceTable, Priority.ALWAYS);
        topPane.setPadding(new Insets(10));

        // Bottom: log view
        Label logLabel = new Label("State Change Log:");
        logLabel.setAccessibleText("State change log label");
        logListView = new ListView<>(logItems);
        logListView.setPrefHeight(200);
        logListView.setAccessibleText("State change log list");
        VBox logPane = new VBox(5, logLabel, logListView);
        logPane.setPadding(new Insets(0, 10, 10, 10));
        VBox.setVgrow(logListView, Priority.ALWAYS);

        // Assemble
        VBox root = new VBox(topPane, logPane);
        VBox.setVgrow(topPane, Priority.ALWAYS);
        VBox.setVgrow(logPane, Priority.SOMETIMES);

        Scene scene = new Scene(root, 900, 650);
        stage.setScene(scene);

        stage.setOnCloseRequest(e -> cleanup());
    }

    @SuppressWarnings("unchecked")
    private TableView<DeviceRow> createDeviceTable() {
        TableView<DeviceRow> table = new TableView<>(deviceRows);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);

        TableColumn<DeviceRow, String> nameCol = new TableColumn<>("Device Name");
        nameCol.setCellValueFactory(cd -> cd.getValue().nameProperty);
        nameCol.setPrefWidth(160);

        TableColumn<DeviceRow, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(cd -> cd.getValue().typeProperty);
        typeCol.setPrefWidth(120);

        TableColumn<DeviceRow, String> areaCol = new TableColumn<>("Area");
        areaCol.setCellValueFactory(cd -> cd.getValue().areaProperty);
        areaCol.setPrefWidth(100);

        TableColumn<DeviceRow, String> stateCol = new TableColumn<>("Current State");
        stateCol.setCellValueFactory(cd -> cd.getValue().stateProperty);
        stateCol.setPrefWidth(200);

        TableColumn<DeviceRow, String> changedCol = new TableColumn<>("Last Changed");
        changedCol.setCellValueFactory(cd -> cd.getValue().lastChangedProperty);
        changedCol.setPrefWidth(100);

        table.getColumns().addAll(nameCol, typeCol, areaCol, stateCol, changedCol);
        return table;
    }

    // ── Control Panel ─────────────────────────────────────────────────────

    private void updateControlPanel(DeviceRow row) {
        controlPanel.getChildren().clear();

        if (row == null) {
            Label placeholder = new Label("Select a device to control it");
            placeholder.setAccessibleText("Device control instructions");
            controlPanel.getChildren().add(placeholder);
            return;
        }

        Label header = new Label("Control: " + row.device.getName());
        header.setStyle("-fx-font-size: 14; -fx-font-weight: bold;");
        header.setAccessibleText("Controlling device " + row.device.getName());
        controlPanel.getChildren().add(header);

        DeviceState currentState;
        synchronized (this) {
            currentState = gateway.queryState(row.device.getId()).join();
        }

        switch (row.device.getType()) {
            case SWITCHED_LIGHT -> buildSwitchedLightControls(row, (LightState) currentState);
            case DIMMABLE_LIGHT -> buildDimmableLightControls(row, (LightState) currentState);
            case RGBW_LIGHT -> buildRgbwLightControls(row, (LightState) currentState);
            case FAN -> buildFanControls(row, (FanState) currentState);
            case SHADE -> buildShadeControls(row, (ShadeState) currentState);
        }
    }

    private void buildSwitchedLightControls(DeviceRow row, LightState current) {
        ToggleButton onOff = new ToggleButton(current.on() ? "ON" : "OFF");
        onOff.setSelected(current.on());
        onOff.setAccessibleText("Toggle " + row.device.getName() + " on or off");
        onOff.setAccessibleHelp("Press to turn the light on or off");
        onOff.setOnAction(e -> {
            boolean on = onOff.isSelected();
            onOff.setText(on ? "ON" : "OFF");
            gateway.applyStateFromGui(row.device.getId(), LightState.switched(on));
        });
        controlPanel.getChildren().add(labeled("Power:", onOff));
    }

    private void buildDimmableLightControls(DeviceRow row, LightState current) {
        ToggleButton onOff = new ToggleButton(current.on() ? "ON" : "OFF");
        onOff.setSelected(current.on());
        onOff.setAccessibleText("Toggle " + row.device.getName() + " on or off");
        onOff.setAccessibleHelp("Press to turn the light on or off");

        Slider brightness = new Slider(0, 100, current.brightness());
        brightness.setShowTickLabels(true);
        brightness.setShowTickMarks(true);
        brightness.setMajorTickUnit(25);
        brightness.setAccessibleText("Brightness slider for " + row.device.getName());
        brightness.setAccessibleHelp("Drag to adjust brightness from 0 to 100 percent");
        Label brightnessLabel = new Label("%d%%".formatted(current.brightness()));
        brightnessLabel.setAccessibleText("Current brightness value");

        brightness.valueProperty().addListener((obs, oldVal, newVal) -> {
            brightnessLabel.setText("%d%%".formatted(newVal.intValue()));
        });

        Button apply = new Button("Apply");
        apply.setAccessibleText("Apply brightness change for " + row.device.getName());
        apply.setAccessibleHelp("Press to apply the current slider value");
        apply.setOnAction(e -> {
            boolean on = onOff.isSelected();
            int bri = (int) brightness.getValue();
            onOff.setText(on ? "ON" : "OFF");
            gateway.applyStateFromGui(row.device.getId(), LightState.dimmable(on, bri));
        });

        onOff.setOnAction(e -> {
            boolean on = onOff.isSelected();
            onOff.setText(on ? "ON" : "OFF");
            int bri = on ? (int) brightness.getValue() : 0;
            gateway.applyStateFromGui(row.device.getId(), LightState.dimmable(on, bri));
        });

        controlPanel.getChildren().addAll(
                labeled("Power:", onOff),
                labeled("Brightness:", new HBox(5, brightness, brightnessLabel)),
                apply
        );
    }

    private void buildRgbwLightControls(DeviceRow row, LightState current) {
        ToggleButton onOff = new ToggleButton(current.on() ? "ON" : "OFF");
        onOff.setSelected(current.on());
        onOff.setAccessibleText("Toggle " + row.device.getName() + " on or off");
        onOff.setAccessibleHelp("Press to turn the light on or off");

        Slider brightness = new Slider(0, 100, current.brightness());
        brightness.setShowTickLabels(true);
        brightness.setShowTickMarks(true);
        brightness.setMajorTickUnit(25);
        brightness.setAccessibleText("Brightness slider for " + row.device.getName());
        brightness.setAccessibleHelp("Drag to adjust brightness from 0 to 100 percent");
        Label brightnessLabel = new Label("%d%%".formatted(current.brightness()));
        brightnessLabel.setAccessibleText("Current brightness value");

        brightness.valueProperty().addListener((obs, oldVal, newVal) -> {
            brightnessLabel.setText("%d%%".formatted(newVal.intValue()));
        });

        TextField colorField = new TextField(current.color() != null ? current.color() : "");
        colorField.setPromptText("#RRGGBB");
        colorField.setAccessibleText("Color hex value for " + row.device.getName());
        colorField.setAccessibleHelp("Enter a hex color code like #FF8800");

        Button apply = new Button("Apply");
        apply.setAccessibleText("Apply changes for " + row.device.getName());
        apply.setAccessibleHelp("Press to apply brightness and color changes");
        apply.setOnAction(e -> {
            boolean on = onOff.isSelected();
            int bri = (int) brightness.getValue();
            String color = colorField.getText().isBlank() ? null : colorField.getText().strip();
            onOff.setText(on ? "ON" : "OFF");
            gateway.applyStateFromGui(row.device.getId(), LightState.rgbw(on, bri, color));
        });

        onOff.setOnAction(e -> {
            boolean on = onOff.isSelected();
            onOff.setText(on ? "ON" : "OFF");
            int bri = on ? (int) brightness.getValue() : 0;
            String color = colorField.getText().isBlank() ? null : colorField.getText().strip();
            gateway.applyStateFromGui(row.device.getId(), LightState.rgbw(on, bri, color));
        });

        controlPanel.getChildren().addAll(
                labeled("Power:", onOff),
                labeled("Brightness:", new HBox(5, brightness, brightnessLabel)),
                labeled("Color:", colorField),
                apply
        );
    }

    private void buildFanControls(DeviceRow row, FanState current) {
        ToggleButton onOff = new ToggleButton(current.on() ? "ON" : "OFF");
        onOff.setSelected(current.on());
        onOff.setAccessibleText("Toggle " + row.device.getName() + " on or off");
        onOff.setAccessibleHelp("Press to turn the fan on or off");

        Spinner<Integer> speedSpinner = new Spinner<>(1, 4, current.on() ? current.speed() : 1);
        speedSpinner.setAccessibleText("Fan speed for " + row.device.getName());
        speedSpinner.setAccessibleHelp("Set fan speed from 1 to 4");

        Button apply = new Button("Apply");
        apply.setAccessibleText("Apply fan speed for " + row.device.getName());
        apply.setAccessibleHelp("Press to apply the current speed setting");
        apply.setOnAction(e -> {
            boolean on = onOff.isSelected();
            int speed = on ? speedSpinner.getValue() : 0;
            onOff.setText(on ? "ON" : "OFF");
            gateway.applyStateFromGui(row.device.getId(),
                    on ? FanState.atSpeed(speed) : FanState.off());
        });

        onOff.setOnAction(e -> {
            boolean on = onOff.isSelected();
            onOff.setText(on ? "ON" : "OFF");
            int speed = on ? speedSpinner.getValue() : 0;
            gateway.applyStateFromGui(row.device.getId(),
                    on ? FanState.atSpeed(speed) : FanState.off());
        });

        controlPanel.getChildren().addAll(
                labeled("Power:", onOff),
                labeled("Speed (1-4):", speedSpinner),
                apply
        );
    }

    private void buildShadeControls(DeviceRow row, ShadeState current) {
        Slider posSlider = new Slider(0, 100, current.position());
        posSlider.setShowTickLabels(true);
        posSlider.setShowTickMarks(true);
        posSlider.setMajorTickUnit(25);
        posSlider.setAccessibleText("Position slider for " + row.device.getName());
        posSlider.setAccessibleHelp("Drag to adjust shade position from 0 (closed) to 100 (open)");
        Label posLabel = new Label("%d%%".formatted(current.position()));
        posLabel.setAccessibleText("Current shade position");

        posSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            posLabel.setText("%d%%".formatted(newVal.intValue()));
        });

        Button apply = new Button("Apply");
        apply.setAccessibleText("Apply position for " + row.device.getName());
        apply.setAccessibleHelp("Press to apply the current position");
        apply.setOnAction(e -> {
            int pos = (int) posSlider.getValue();
            gateway.applyStateFromGui(row.device.getId(), ShadeState.atPosition(pos));
        });

        controlPanel.getChildren().addAll(
                labeled("Position:", new HBox(5, posSlider, posLabel)),
                apply
        );
    }

    private HBox labeled(String labelText, javafx.scene.Node control) {
        Label label = new Label(labelText);
        label.setMinWidth(80);
        label.setAccessibleText(labelText);
        HBox box = new HBox(8, label, control);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    // ── Data & Listeners ──────────────────────────────────────────────────

    private void populateInitialData() {
        Map<String, Device> allDevices = gateway.getAllDevices();
        Map<String, DeviceState> allStates = gateway.getAllStates();

        for (var entry : allDevices.entrySet()) {
            Device device = entry.getValue();
            DeviceState state = allStates.get(entry.getKey());
            DeviceRow row = new DeviceRow(device, state);
            deviceRows.add(row);
            deviceRowMap.put(device.getId(), row);
        }

        // Populate initial log entries
        for (var logEntry : gateway.getLogEntries()) {
            logItems.add(logEntry.toString());
        }
        scrollLogToBottom();
    }

    private void registerListeners() {
        stateListener = (deviceId, newState) -> Platform.runLater(() -> {
            DeviceRow row = deviceRowMap.get(deviceId);
            if (row != null) {
                row.updateState(newState);
                deviceTable.refresh();
                // Refresh control panel if this device is selected
                DeviceRow selected = deviceTable.getSelectionModel().getSelectedItem();
                if (selected != null && selected.device.getId().equals(deviceId)) {
                    updateControlPanel(selected);
                }
            }
        });
        gateway.subscribe(stateListener);

        logListener = logEntry -> Platform.runLater(() -> {
            logItems.add(logEntry.toString());
            scrollLogToBottom();
        });
        gateway.addLogListener(logListener);
    }

    private void scrollLogToBottom() {
        if (!logItems.isEmpty()) {
            logListView.scrollTo(logItems.size() - 1);
        }
    }

    private void cleanup() {
        gateway.unsubscribe(stateListener);
        gateway.removeLogListener(logListener);
    }

    // ── Table Row Model ───────────────────────────────────────────────────

    /**
     * Observable row model for the device table.
     */
    static class DeviceRow {
        final Device device;
        final SimpleStringProperty nameProperty;
        final SimpleStringProperty typeProperty;
        final SimpleStringProperty areaProperty;
        final SimpleStringProperty stateProperty;
        final SimpleStringProperty lastChangedProperty;

        DeviceRow(Device device, DeviceState state) {
            this.device = device;
            this.nameProperty = new SimpleStringProperty(device.getName());
            this.typeProperty = new SimpleStringProperty(formatType(device.getType()));
            this.areaProperty = new SimpleStringProperty(
                    device.getAreaId() != null ? device.getAreaId() : "");
            this.stateProperty = new SimpleStringProperty(DeviceStateLog.formatState(state));
            this.lastChangedProperty = new SimpleStringProperty("init");
        }

        void updateState(DeviceState newState) {
            stateProperty.set(DeviceStateLog.formatState(newState));
            lastChangedProperty.set(
                    DateTimeFormatter.ofPattern("HH:mm:ss")
                            .withZone(ZoneId.systemDefault())
                            .format(java.time.Instant.now()));
        }

        private static String formatType(DeviceType type) {
            return switch (type) {
                case SWITCHED_LIGHT -> "Switched Light";
                case DIMMABLE_LIGHT -> "Dimmable Light";
                case RGBW_LIGHT -> "RGBW Light";
                case FAN -> "Fan";
                case SHADE -> "Shade";
            };
        }
    }
}
