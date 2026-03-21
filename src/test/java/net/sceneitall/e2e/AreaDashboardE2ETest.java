package net.sceneitall.e2e;

import net.sceneitall.adapter.inmemory.InMemoryAreaRepository;
import net.sceneitall.adapter.inmemory.InMemoryDeviceGateway;
import net.sceneitall.adapter.inmemory.InMemorySceneRepository;
import net.sceneitall.domain.service.AreaService;
import net.sceneitall.domain.service.DeviceService;
import net.sceneitall.domain.service.SceneService;
import net.sceneitall.ui.component.DeviceCard;
import net.sceneitall.ui.controller.AreaDashboardController;
import net.sceneitall.ui.viewmodel.AreaDashboardViewModel;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end test for the Area Dashboard view using TestFX with accessibility locators.
 * Uses ONLY accessibleText for node lookup (not fx:id selectors like #myNode).
 */
class AreaDashboardE2ETest extends ApplicationTest {

    private AreaDashboardViewModel viewModel;

    @BeforeAll
    static void checkJavaFxAvailable() {
        // Skip on headless Linux (CI) where no display is available
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("linux")) {
            String display = System.getenv("DISPLAY");
            Assumptions.assumeTrue(display != null && !display.isEmpty(),
                    "Skipping TestFX test: no DISPLAY available on headless Linux");
        }
    }

    @Override
    public void start(Stage stage) throws Exception {
        // Wire up the dashboard with in-memory adapters (no AppConfig/static state needed)
        InMemoryDeviceGateway deviceGateway = new InMemoryDeviceGateway();
        InMemoryAreaRepository areaRepo = new InMemoryAreaRepository();
        InMemorySceneRepository sceneRepo = new InMemorySceneRepository();

        DeviceService deviceService = new DeviceService(deviceGateway, areaRepo);
        AreaService areaService = new AreaService(areaRepo);
        SceneService sceneService = new SceneService(sceneRepo, areaRepo, deviceGateway);

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/net/sceneitall/ui/view/AreaDashboardView.fxml"));
        Parent root = loader.load();

        AreaDashboardController controller = loader.getController();
        viewModel = new AreaDashboardViewModel(deviceService, areaService, sceneService);
        controller.setViewModel(viewModel);

        Scene scene = new Scene(root, 900, 700);
        stage.setScene(scene);
        stage.show();
    }

    // --- Helper: look up nodes by accessibleText ---

    @SuppressWarnings("unchecked")
    private <T extends Node> T findByAccessibleText(String text) {
        return (T) lookup(node -> text.equals(node.getAccessibleText())).query();
    }

    @SuppressWarnings("unchecked")
    private <T extends Node> java.util.Set<T> findAllByAccessibleText(String text) {
        return (java.util.Set<T>) lookup(node -> text.equals(node.getAccessibleText())).queryAll();
    }

    // --- Tests ---

    @Test
    void dashboardShowsHomeAsCurrentArea() {
        // The dashboard should launch showing "Home" as the current area
        Label areaName = findByAccessibleText("Current area name");
        assertThat(areaName).isNotNull();
        assertThat(areaName.getText()).isEqualTo("Home");
    }

    @Test
    void dashboardShowsAreaDashboardRoot() {
        Node dashboard = findByAccessibleText("Area Dashboard");
        assertThat(dashboard).isNotNull();
    }

    @Test
    void breadcrumbShowsHomeAsRoot() {
        Node breadcrumbBar = findByAccessibleText("Breadcrumb navigation");
        assertThat(breadcrumbBar).isNotNull();

        // At Home level, breadcrumb should show "Home" as current area
        Node currentBreadcrumb = findByAccessibleText("Current area: Home");
        assertThat(currentBreadcrumb).isNotNull();
    }

    @Test
    void navigateToChildArea_updatesBreadcrumb() {
        // Home has child areas: Downstairs, Upstairs
        // Click on the "Downstairs" area tile
        Node downstairsTile = lookup(node ->
                node.getAccessibleText() != null
                        && node.getAccessibleText().startsWith("Navigate to Downstairs")
        ).query();
        assertThat(downstairsTile).isNotNull();

        clickOn(downstairsTile);

        // After navigation, area name should change
        Label areaName = findByAccessibleText("Current area name");
        assertThat(areaName.getText()).isEqualTo("Downstairs");

        // Breadcrumb should now show Home > Downstairs
        Node homeBreadcrumb = findByAccessibleText("Navigate to Home");
        assertThat(homeBreadcrumb).isNotNull();
        Node currentBreadcrumb = findByAccessibleText("Current area: Downstairs");
        assertThat(currentBreadcrumb).isNotNull();
    }

    @Test
    void navigateToLeafArea_showsDeviceCards() {
        // Navigate: Home -> Downstairs -> Living Room
        Node downstairsTile = lookup(node ->
                node.getAccessibleText() != null
                        && node.getAccessibleText().startsWith("Navigate to Downstairs")
        ).query();
        clickOn(downstairsTile);

        Node livingRoomTile = lookup(node ->
                node.getAccessibleText() != null
                        && node.getAccessibleText().startsWith("Navigate to Living Room")
        ).query();
        clickOn(livingRoomTile);

        // Should now show Living Room with device cards
        Label areaName = findByAccessibleText("Current area name");
        assertThat(areaName.getText()).isEqualTo("Living Room");

        // Living Room has 6 devices, check that device cards are present
        Node devicePane = findByAccessibleText("Devices in the current area");
        assertThat(devicePane).isNotNull();

        // Find a specific device card by accessible text
        // "Living Room Overhead" is a dimmable light at 80%
        Node overheadCard = lookup(node ->
                node.getAccessibleText() != null
                        && node.getAccessibleText().contains("Living Room Overhead")
        ).query();
        assertThat(overheadCard).isNotNull();
        assertThat(overheadCard.getAccessibleText()).contains("Dimmable Light");
    }

    @Test
    void toggleDevice_changesStateText() {
        // Navigate to Living Room (has devices)
        navigateToLivingRoom();

        // Find the "Living Room Overhead" device card - it starts ON at 80%
        Node overheadCard = lookup(node ->
                node.getAccessibleText() != null
                        && node.getAccessibleText().contains("Living Room Overhead")
                        && node instanceof DeviceCard
        ).query();
        assertThat(overheadCard).isNotNull();
        assertThat(overheadCard.getAccessibleText()).contains("On");

        // Find and click the toggle button for this device
        Button toggleBtn = lookup(node ->
                node instanceof Button btn
                        && btn.getAccessibleText() != null
                        && btn.getAccessibleText().equals("Toggle Living Room Overhead")
        ).query();
        assertThat(toggleBtn).isNotNull();
        assertThat(toggleBtn.getText()).isEqualTo("Turn Off");

        clickOn(toggleBtn);

        // After toggle, the device should be OFF
        // The card's accessible text should now contain "Off"
        Node updatedCard = lookup(node ->
                node.getAccessibleText() != null
                        && node.getAccessibleText().contains("Living Room Overhead")
                        && node instanceof DeviceCard
        ).query();
        assertThat(updatedCard.getAccessibleText()).contains("Off");

        // Toggle button text should now say "Turn On"
        Button updatedToggle = lookup(node ->
                node instanceof Button btn
                        && btn.getAccessibleText() != null
                        && btn.getAccessibleText().equals("Toggle Living Room Overhead")
        ).query();
        assertThat(updatedToggle.getText()).isEqualTo("Turn On");
    }

    @Test
    void sceneSelector_isPresent() {
        Node sceneCombo = findByAccessibleText("Scene selector dropdown");
        assertThat(sceneCombo).isNotNull();
        assertThat(sceneCombo).isInstanceOf(ComboBox.class);
    }

    @Test
    void applySceneButton_isPresent() {
        Node applyBtn = findByAccessibleText("Apply selected scene");
        assertThat(applyBtn).isNotNull();
        assertThat(applyBtn).isInstanceOf(Button.class);
    }

    @Test
    void statusMessage_isPresent() {
        Node statusLabel = findByAccessibleText("Status message");
        assertThat(statusLabel).isNotNull();
    }

    @Test
    void navigateToBedroom_showsDevices() {
        // Navigate: Home -> Upstairs -> Bedroom
        Node upstairsTile = lookup(node ->
                node.getAccessibleText() != null
                        && node.getAccessibleText().startsWith("Navigate to Upstairs")
        ).query();
        clickOn(upstairsTile);

        Node bedroomTile = lookup(node ->
                node.getAccessibleText() != null
                        && node.getAccessibleText().startsWith("Navigate to Bedroom")
        ).query();
        clickOn(bedroomTile);

        Label areaName = findByAccessibleText("Current area name");
        assertThat(areaName.getText()).isEqualTo("Bedroom");

        // Bedroom has "Bedroom Overhead" (off), "Bedside Lamp" (off), "Bedroom Fan" (off), "Bedroom Blinds" (closed)
        Node bedroomOverhead = lookup(node ->
                node.getAccessibleText() != null
                        && node.getAccessibleText().contains("Bedroom Overhead")
        ).query();
        assertThat(bedroomOverhead).isNotNull();
        assertThat(bedroomOverhead.getAccessibleText()).contains("Off");
    }

    @Test
    void breadcrumbNavigation_clickHomeTakeYouBack() {
        // Navigate to a child area first
        Node downstairsTile = lookup(node ->
                node.getAccessibleText() != null
                        && node.getAccessibleText().startsWith("Navigate to Downstairs")
        ).query();
        clickOn(downstairsTile);

        // Verify we're at Downstairs
        Label areaName = findByAccessibleText("Current area name");
        assertThat(areaName.getText()).isEqualTo("Downstairs");

        // Click the Home breadcrumb link to go back
        Node homeBreadcrumb = findByAccessibleText("Navigate to Home");
        assertThat(homeBreadcrumb).isNotNull();
        clickOn(homeBreadcrumb);

        // Should be back at Home
        areaName = findByAccessibleText("Current area name");
        assertThat(areaName.getText()).isEqualTo("Home");
    }

    // --- Helper methods ---

    private void navigateToLivingRoom() {
        Node downstairsTile = lookup(node ->
                node.getAccessibleText() != null
                        && node.getAccessibleText().startsWith("Navigate to Downstairs")
        ).query();
        clickOn(downstairsTile);

        Node livingRoomTile = lookup(node ->
                node.getAccessibleText() != null
                        && node.getAccessibleText().startsWith("Navigate to Living Room")
        ).query();
        clickOn(livingRoomTile);
    }
}
