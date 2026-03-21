package net.sceneitall.e2e;

import net.sceneitall.adapter.inmemory.InMemoryAreaRepository;
import net.sceneitall.adapter.inmemory.InMemoryDeviceGateway;
import net.sceneitall.adapter.inmemory.InMemorySceneRepository;
import net.sceneitall.domain.service.AreaService;
import net.sceneitall.domain.service.DeviceService;
import net.sceneitall.domain.service.SceneService;
import net.sceneitall.ui.controller.SceneBuilderController;
import net.sceneitall.ui.viewmodel.SceneBuilderViewModel;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end test for the Scene Builder wizard using TestFX with accessibility locators.
 */
class SceneBuilderE2ETest extends ApplicationTest {

    private SceneBuilderViewModel viewModel;
    private boolean saveCompleted;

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
        InMemorySceneRepository sceneRepo = new InMemorySceneRepository();

        DeviceService deviceService = new DeviceService(deviceGateway, areaRepo);
        AreaService areaService = new AreaService(areaRepo);
        SceneService sceneService = new SceneService(sceneRepo, areaRepo, deviceGateway);

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/net/sceneitall/ui/view/SceneBuilderView.fxml"));
        Parent root = loader.load();

        SceneBuilderController controller = loader.getController();
        viewModel = new SceneBuilderViewModel(sceneService, deviceService, areaService);
        saveCompleted = false;
        viewModel.setOnSaveComplete(() -> saveCompleted = true);
        controller.setViewModel(viewModel);
        viewModel.initNewScene();

        Scene scene = new Scene(root, 900, 700);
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
    void sceneBuilderWizard_isPresent() {
        Node wizard = findByAccessibleText("Scene builder wizard");
        assertThat(wizard).isNotNull();
    }

    @Test
    void wizardTitle_showsNewScene() {
        Label title = findByAccessibleText("Scene builder title");
        assertThat(title).isNotNull();
        assertThat(title.getText()).isEqualTo("New Scene");
    }

    @Test
    void stepIndicator_showsStep1() {
        Label stepIndicator = findByAccessibleText("Step indicator");
        assertThat(stepIndicator).isNotNull();
        assertThat(stepIndicator.getText()).contains("1");
    }

    @Test
    void sceneNameInput_isPresent() {
        TextField nameField = findByAccessibleText("Scene name input");
        assertThat(nameField).isNotNull();
    }

    @Test
    void navigationButtons_arePresent() {
        Button backBtn = findByAccessibleText("Back");
        assertThat(backBtn).isNotNull();

        Button nextBtn = findByAccessibleText("Next");
        assertThat(nextBtn).isNotNull();

        Button cancelBtn = findByAccessibleText("Cancel");
        assertThat(cancelBtn).isNotNull();

        Button saveBtn = findByAccessibleText("Save scene");
        assertThat(saveBtn).isNotNull();
    }

    @Test
    void enterName_andClickNext_proceedsToStep2() {
        // Type a scene name
        TextField nameField = findByAccessibleText("Scene name input");
        clickOn(nameField);
        write("My Test Scene");

        // Click Next
        Button nextBtn = findByAccessibleText("Next");
        clickOn(nextBtn);

        // Step indicator should now show step 2
        Label stepIndicator = findByAccessibleText("Step indicator");
        assertThat(stepIndicator.getText()).contains("2");

        // Device selection table should be visible
        Node deviceTable = findByAccessibleText("Device selection table");
        assertThat(deviceTable).isNotNull();
        assertThat(deviceTable.isVisible()).isTrue();
    }

    @Test
    void clickBack_returnsToStep1() {
        // Go to step 2 first
        TextField nameField = findByAccessibleText("Scene name input");
        clickOn(nameField);
        write("Temp Scene");

        Button nextBtn = findByAccessibleText("Next");
        clickOn(nextBtn);

        // Verify at step 2
        Label stepIndicator = findByAccessibleText("Step indicator");
        assertThat(stepIndicator.getText()).contains("2");

        // Click Back
        Button backBtn = findByAccessibleText("Back");
        clickOn(backBtn);

        // Should be back at step 1
        stepIndicator = findByAccessibleText("Step indicator");
        assertThat(stepIndicator.getText()).contains("1");

        // Scene name field should still have the entered text
        nameField = findByAccessibleText("Scene name input");
        assertThat(nameField.getText()).isEqualTo("Temp Scene");
    }

    @Test
    void statusMessage_isPresent() {
        Node statusLabel = findByAccessibleText("Status message");
        assertThat(statusLabel).isNotNull();
    }

    @Test
    void wizardStepContent_isPresent() {
        Node wizardContent = findByAccessibleText("Wizard step content");
        assertThat(wizardContent).isNotNull();
    }
}
