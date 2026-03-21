package net.sceneitall.e2e;

import net.sceneitall.adapter.inmemory.InMemoryAreaRepository;
import net.sceneitall.adapter.inmemory.InMemoryDeviceGateway;
import net.sceneitall.adapter.inmemory.InMemorySceneRepository;
import net.sceneitall.domain.service.AreaService;
import net.sceneitall.domain.service.DeviceService;
import net.sceneitall.ui.controller.DeviceSetupController;
import net.sceneitall.ui.viewmodel.DeviceSetupViewModel;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end test for Device Setup view using TestFX with accessibility locators.
 */
class DeviceControlE2ETest extends ApplicationTest {

    private DeviceSetupViewModel viewModel;

    @BeforeAll
    static void checkJavaFxAvailable() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("linux")) {
            String display = System.getenv("DISPLAY");
            Assumptions.assumeTrue(display != null && !display.isEmpty(),
                    "Skipping TestFX test: no DISPLAY available on headless Linux");
        }
    }

    @Override
    public void start(Stage stage) throws Exception {
        InMemoryDeviceGateway deviceGateway = new InMemoryDeviceGateway();
        InMemoryAreaRepository areaRepo = new InMemoryAreaRepository();

        DeviceService deviceService = new DeviceService(deviceGateway, areaRepo);
        AreaService areaService = new AreaService(areaRepo);

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/net/sceneitall/ui/view/DeviceSetupView.fxml"));
        Parent root = loader.load();

        DeviceSetupController controller = loader.getController();
        viewModel = new DeviceSetupViewModel(deviceService, areaService);
        controller.setViewModel(viewModel);

        Scene scene = new Scene(root, 800, 600);
        stage.setScene(scene);
        stage.show();
    }

    // --- Helper: look up nodes by accessibleText ---

    @SuppressWarnings("unchecked")
    private <T extends Node> T findByAccessibleText(String text) {
        return (T) lookup(node -> text.equals(node.getAccessibleText())).query();
    }

    // --- Tests ---

    @Test
    void deviceSetupScreen_isPresent() {
        Node setupScreen = findByAccessibleText("Device Setup screen");
        assertThat(setupScreen).isNotNull();
    }

    @Test
    void discoverButton_isPresent() {
        Button discoverBtn = findByAccessibleText("Discover Devices");
        assertThat(discoverBtn).isNotNull();
        assertThat(discoverBtn.getText()).isEqualTo("Discover Devices");
    }

    @Test
    void statusMessage_isPresent() {
        Node statusLabel = findByAccessibleText("Status message");
        assertThat(statusLabel).isNotNull();
    }

    @Test
    void discoveredDevicesList_isPresent() {
        Node deviceList = findByAccessibleText("Discovered devices");
        assertThat(deviceList).isNotNull();
        assertThat(deviceList).isInstanceOf(ListView.class);
    }

    @Test
    void clickDiscover_showsDevices() {
        // Click the discover button
        Button discoverBtn = findByAccessibleText("Discover Devices");
        clickOn(discoverBtn);

        // The in-memory gateway populates devices synchronously via CompletableFuture.completedFuture
        // After discovery, the list should have items
        @SuppressWarnings("unchecked")
        ListView<Object> deviceList = (ListView<Object>) findByAccessibleText("Discovered devices");
        assertThat(deviceList.getItems()).isNotEmpty();

        // Status should update to show found count
        Label statusLabel = findByAccessibleText("Status message");
        assertThat(statusLabel.getText()).contains("device");
    }

    @Test
    void selectDevice_showsConfigureForm() {
        // First discover devices
        Button discoverBtn = findByAccessibleText("Discover Devices");
        clickOn(discoverBtn);

        // Click on the first item in the discovered devices list
        @SuppressWarnings("unchecked")
        ListView<Object> deviceList = (ListView<Object>) findByAccessibleText("Discovered devices");
        assertThat(deviceList.getItems()).isNotEmpty();

        // Click the first item in the list
        clickOn(deviceList.lookup(".list-cell"));

        // The setup form should now be visible
        // The name field should be populated with the device's current name
        TextField nameField = findByAccessibleText("Device name");
        assertThat(nameField).isNotNull();
        assertThat(nameField.getText()).isNotBlank();
    }

    @Test
    void configureDevice_nameAndArea() {
        // Discover and select a device
        Button discoverBtn = findByAccessibleText("Discover Devices");
        clickOn(discoverBtn);

        @SuppressWarnings("unchecked")
        ListView<Object> deviceList = (ListView<Object>) findByAccessibleText("Discovered devices");
        clickOn(deviceList.lookup(".list-cell"));

        // Change the device name
        TextField nameField = findByAccessibleText("Device name");
        assertThat(nameField).isNotNull();
        nameField.clear();
        clickOn(nameField);
        write("My Custom Device Name");

        // The area assignment combo should be available
        Node areaCombo = findByAccessibleText("Area assignment");
        assertThat(areaCombo).isNotNull();

        // The add device button should be available
        Button addBtn = findByAccessibleText("Add Device");
        assertThat(addBtn).isNotNull();
    }

    @Test
    void addDevice_showsSuccessMessage() {
        // Discover and select
        Button discoverBtn = findByAccessibleText("Discover Devices");
        clickOn(discoverBtn);

        @SuppressWarnings("unchecked")
        ListView<Object> deviceList = (ListView<Object>) findByAccessibleText("Discovered devices");
        clickOn(deviceList.lookup(".list-cell"));

        // Click Add Device
        Button addBtn = findByAccessibleText("Add Device");
        clickOn(addBtn);

        // Success message should appear
        Node successMsg = findByAccessibleText("Setup success message");
        assertThat(successMsg).isNotNull();

        // "Set Up Another" button should be visible
        Button setupAnother = findByAccessibleText("Set Up Another device");
        assertThat(setupAnother).isNotNull();

        // "Go to Dashboard" button should be visible
        Button goToDash = findByAccessibleText("Go to Dashboard");
        assertThat(goToDash).isNotNull();
    }

    @Test
    void setupAnother_resetsForm() {
        // Go through full setup flow
        Button discoverBtn = findByAccessibleText("Discover Devices");
        clickOn(discoverBtn);

        @SuppressWarnings("unchecked")
        ListView<Object> deviceList = (ListView<Object>) findByAccessibleText("Discovered devices");
        clickOn(deviceList.lookup(".list-cell"));

        Button addBtn = findByAccessibleText("Add Device");
        clickOn(addBtn);

        // Click "Set Up Another"
        Button setupAnother = findByAccessibleText("Set Up Another device");
        clickOn(setupAnother);

        // Status should indicate devices are available
        Label statusLabel = findByAccessibleText("Status message");
        assertThat(statusLabel.getText()).contains("device");
    }

    @Test
    void errorMessage_isPresent() {
        Node errorLabel = findByAccessibleText("Error message");
        assertThat(errorLabel).isNotNull();
    }
}
