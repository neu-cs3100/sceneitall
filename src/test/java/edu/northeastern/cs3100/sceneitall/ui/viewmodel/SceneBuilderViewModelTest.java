package edu.northeastern.cs3100.sceneitall.ui.viewmodel;

import edu.northeastern.cs3100.sceneitall.adapter.inmemory.InMemoryAreaRepository;
import edu.northeastern.cs3100.sceneitall.adapter.inmemory.InMemoryDeviceGateway;
import edu.northeastern.cs3100.sceneitall.adapter.inmemory.InMemorySceneRepository;
import edu.northeastern.cs3100.sceneitall.domain.model.*;
import edu.northeastern.cs3100.sceneitall.domain.service.AreaService;
import edu.northeastern.cs3100.sceneitall.domain.service.DeviceService;
import edu.northeastern.cs3100.sceneitall.domain.service.SceneService;
import edu.northeastern.cs3100.sceneitall.ui.viewmodel.SceneBuilderViewModel.WizardStep;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class SceneBuilderViewModelTest {

    private InMemorySceneRepository sceneRepo;
    private InMemoryAreaRepository areaRepo;
    private InMemoryDeviceGateway gateway;
    private SceneService sceneService;
    private DeviceService deviceService;
    private AreaService areaService;
    private SceneBuilderViewModel vm;

    @BeforeEach
    void setUp() {
        sceneRepo = new InMemorySceneRepository();
        areaRepo = new InMemoryAreaRepository();
        gateway = new InMemoryDeviceGateway();
        sceneService = new SceneService(sceneRepo, areaRepo, gateway);
        deviceService = new DeviceService(gateway, areaRepo);
        areaService = new AreaService(areaRepo);
        vm = new SceneBuilderViewModel(sceneService, deviceService, areaService);
    }

    // ---- Initialization ----

    @Test
    void initNewScene_startsAtNameStep() {
        vm.initNewScene();
        assertThat(vm.currentStepProperty().get()).isEqualTo(WizardStep.NAME_SCENE);
    }

    @Test
    void initNewScene_clearsSceneName() {
        vm.sceneNameProperty().set("Something");
        vm.initNewScene();
        assertThat(vm.sceneNameProperty().get()).isEmpty();
    }

    @Test
    void initNewScene_loadsAvailableDevices() {
        vm.initNewScene();
        assertThat(vm.getAvailableDevices()).isNotEmpty();
    }

    @Test
    void initNewScene_loadsAvailableAreas() {
        vm.initNewScene();
        assertThat(vm.getAvailableAreas()).isNotEmpty();
    }

    @Test
    void initNewScene_editModeIsFalse() {
        vm.initNewScene();
        assertThat(vm.editModeProperty().get()).isFalse();
    }

    // ---- Edit mode ----

    @Test
    void initEditScene_setsEditMode() {
        vm.initEditScene("movie-night");
        assertThat(vm.editModeProperty().get()).isTrue();
    }

    @Test
    void initEditScene_loadsSceneName() {
        vm.initEditScene("movie-night");
        assertThat(vm.sceneNameProperty().get()).isEqualTo("Movie Night");
    }

    @Test
    void initEditScene_selectsSceneDevices() {
        vm.initEditScene("movie-night");
        long selectedCount = vm.getAvailableDevices().stream()
                .filter(SceneBuilderViewModel.DeviceSelectionItem::isSelected)
                .count();
        // Movie Night has 6 device states
        assertThat(selectedCount).isEqualTo(6);
    }

    @Test
    void initEditScene_populatesDeviceConfigs() {
        vm.initEditScene("movie-night");
        // Build configs from selected devices
        assertThat(vm.getDeviceConfigs()).isNotEmpty();
    }

    // ---- Wizard Navigation ----

    @Test
    void canGoNext_isFalseWhenNameIsBlank() {
        vm.initNewScene();
        vm.sceneNameProperty().set("");
        assertThat(vm.canGoNextProperty().get()).isFalse();
    }

    @Test
    void canGoNext_isTrueWhenNameIsNonBlank() {
        vm.initNewScene();
        vm.sceneNameProperty().set("Test Scene");
        assertThat(vm.canGoNextProperty().get()).isTrue();
    }

    @Test
    void canGoBack_isFalseAtFirstStep() {
        vm.initNewScene();
        assertThat(vm.canGoBackProperty().get()).isFalse();
    }

    @Test
    void goNext_advancesToSelectDevices() {
        vm.initNewScene();
        vm.sceneNameProperty().set("Test Scene");
        vm.goNext();
        assertThat(vm.currentStepProperty().get()).isEqualTo(WizardStep.SELECT_DEVICES);
    }

    @Test
    void goNext_doesNotAdvanceWithBlankName() {
        vm.initNewScene();
        vm.sceneNameProperty().set("");
        vm.goNext();
        // Should stay at NAME_SCENE
        assertThat(vm.currentStepProperty().get()).isEqualTo(WizardStep.NAME_SCENE);
    }

    @Test
    void goNext_fromSelectDevices_requiresSelection() {
        vm.initNewScene();
        vm.sceneNameProperty().set("Test Scene");
        vm.goNext(); // -> SELECT_DEVICES

        // No devices selected
        vm.goNext(); // should not advance
        assertThat(vm.currentStepProperty().get()).isEqualTo(WizardStep.SELECT_DEVICES);
    }

    @Test
    void goNext_fromSelectDevices_advancesWithSelection() {
        vm.initNewScene();
        vm.sceneNameProperty().set("Test Scene");
        vm.goNext(); // -> SELECT_DEVICES

        // Select a device
        vm.getAvailableDevices().getFirst().selectedProperty().set(true);
        vm.goNext(); // -> CONFIGURE_STATES

        assertThat(vm.currentStepProperty().get()).isEqualTo(WizardStep.CONFIGURE_STATES);
        assertThat(vm.getDeviceConfigs()).hasSize(1);
    }

    @Test
    void goNext_fromConfigureStates_advancesToAssignArea() {
        navigateToConfigureStates();
        vm.goNext(); // -> ASSIGN_AREA
        assertThat(vm.currentStepProperty().get()).isEqualTo(WizardStep.ASSIGN_AREA);
    }

    @Test
    void goNext_fromAssignArea_advancesToReview() {
        navigateToAssignArea();
        vm.goNext(); // -> REVIEW_SAVE
        assertThat(vm.currentStepProperty().get()).isEqualTo(WizardStep.REVIEW_SAVE);
    }

    @Test
    void goBack_fromSelectDevices_returnsToName() {
        vm.initNewScene();
        vm.sceneNameProperty().set("Test Scene");
        vm.goNext(); // -> SELECT_DEVICES
        vm.goBack(); // -> NAME_SCENE
        assertThat(vm.currentStepProperty().get()).isEqualTo(WizardStep.NAME_SCENE);
    }

    @Test
    void canGoBack_isTrueAfterFirstStep() {
        vm.initNewScene();
        vm.sceneNameProperty().set("Test Scene");
        vm.goNext();
        assertThat(vm.canGoBackProperty().get()).isTrue();
    }

    @Test
    void canSave_isTrueOnlyAtReviewStep() {
        vm.initNewScene();
        assertThat(vm.canSaveProperty().get()).isFalse();

        navigateToReview();
        assertThat(vm.canSaveProperty().get()).isTrue();
    }

    // ---- Validation ----

    @Test
    void goNext_withDuplicateName_staysOnNameStep() {
        vm.initNewScene();
        vm.sceneNameProperty().set("Movie Night"); // already exists
        vm.goNext();
        assertThat(vm.currentStepProperty().get()).isEqualTo(WizardStep.NAME_SCENE);
        assertThat(vm.nameValidationErrorProperty().get()).isNotEmpty();
    }

    // ---- Device Configuration ----

    @Test
    void deviceConfigItem_toDeviceTargetState_lightSwitched() {
        var config = new SceneBuilderViewModel.DeviceConfigItem("d1", "Light", DeviceType.SWITCHED_LIGHT);
        config.onProperty().set(true);

        var dts = config.toDeviceTargetState();
        assertThat(dts.deviceId()).isEqualTo("d1");
        assertThat(dts.targetState()).isEqualTo(LightState.switched(true));
    }

    @Test
    void deviceConfigItem_toDeviceTargetState_lightDimmable() {
        var config = new SceneBuilderViewModel.DeviceConfigItem("d1", "Light", DeviceType.DIMMABLE_LIGHT);
        config.onProperty().set(true);
        config.brightnessProperty().set(75);

        var dts = config.toDeviceTargetState();
        assertThat(dts.targetState()).isEqualTo(LightState.dimmable(true, 75));
    }

    @Test
    void deviceConfigItem_toDeviceTargetState_rgbwLight() {
        var config = new SceneBuilderViewModel.DeviceConfigItem("d1", "Light", DeviceType.RGBW_LIGHT);
        config.onProperty().set(true);
        config.brightnessProperty().set(50);
        config.colorProperty().set("#FF0000");

        var dts = config.toDeviceTargetState();
        assertThat(dts.targetState()).isEqualTo(LightState.rgbw(true, 50, "#FF0000"));
    }

    @Test
    void deviceConfigItem_toDeviceTargetState_fanOn() {
        var config = new SceneBuilderViewModel.DeviceConfigItem("d1", "Fan", DeviceType.FAN);
        config.onProperty().set(true);
        config.fanSpeedProperty().set(3);

        var dts = config.toDeviceTargetState();
        assertThat(dts.targetState()).isEqualTo(FanState.atSpeed(3));
    }

    @Test
    void deviceConfigItem_toDeviceTargetState_fanOff() {
        var config = new SceneBuilderViewModel.DeviceConfigItem("d1", "Fan", DeviceType.FAN);
        config.onProperty().set(false);

        var dts = config.toDeviceTargetState();
        assertThat(dts.targetState()).isEqualTo(FanState.off());
    }

    @Test
    void deviceConfigItem_toDeviceTargetState_shade() {
        var config = new SceneBuilderViewModel.DeviceConfigItem("d1", "Shade", DeviceType.SHADE);
        config.shadePositionProperty().set(75);

        var dts = config.toDeviceTargetState();
        assertThat(dts.targetState()).isEqualTo(ShadeState.atPosition(75));
    }

    @Test
    void deviceConfigItem_getStateSummary() {
        var light = new SceneBuilderViewModel.DeviceConfigItem("d1", "Light", DeviceType.DIMMABLE_LIGHT);
        light.onProperty().set(true);
        light.brightnessProperty().set(50);
        assertThat(light.getStateSummary()).isEqualTo("On, 50%");

        var fan = new SceneBuilderViewModel.DeviceConfigItem("d2", "Fan", DeviceType.FAN);
        fan.onProperty().set(true);
        fan.fanSpeedProperty().set(3);
        assertThat(fan.getStateSummary()).isEqualTo("On, Speed 3");

        var shade = new SceneBuilderViewModel.DeviceConfigItem("d3", "Shade", DeviceType.SHADE);
        shade.shadePositionProperty().set(0);
        assertThat(shade.getStateSummary()).isEqualTo("0% open");
    }

    @Test
    void deviceConfigItem_loadFromTargetState() {
        var config = new SceneBuilderViewModel.DeviceConfigItem("d1", "Light", DeviceType.DIMMABLE_LIGHT);
        config.loadFromTargetState(new DeviceTargetState("d1", LightState.dimmable(true, 42)));
        assertThat(config.onProperty().get()).isTrue();
        assertThat(config.brightnessProperty().get()).isEqualTo(42);
    }

    // ---- Save ----

    @Test
    void save_createsNewScene() {
        navigateToReview();

        int scenesBeforeSave = sceneService.getAllScenes().size();
        vm.save();

        assertThat(sceneService.getAllScenes()).hasSize(scenesBeforeSave + 1);
    }

    @Test
    void save_updatesExistingSceneInEditMode() {
        vm.initEditScene("movie-night");
        vm.sceneNameProperty().set("Movie Night Updated");

        // Navigate to review step
        vm.goNext(); // -> SELECT_DEVICES
        vm.goNext(); // -> CONFIGURE_STATES
        vm.goNext(); // -> ASSIGN_AREA
        vm.goNext(); // -> REVIEW_SAVE

        vm.save();

        assertThat(sceneService.getScene("movie-night").orElseThrow().getName())
                .isEqualTo("Movie Night Updated");
    }

    @Test
    void save_invokesOnSaveCompleteCallback() {
        navigateToReview();

        boolean[] called = {false};
        vm.setOnSaveComplete(() -> called[0] = true);
        vm.save();

        assertThat(called[0]).isTrue();
    }

    // ---- Selection count ----

    @Test
    void getSelectedDeviceCount_returnsCorrectCount() {
        vm.initNewScene();
        assertThat(vm.getSelectedDeviceCount()).isZero();

        vm.getAvailableDevices().get(0).selectedProperty().set(true);
        vm.getAvailableDevices().get(1).selectedProperty().set(true);
        assertThat(vm.getSelectedDeviceCount()).isEqualTo(2);
    }

    // ---- Helper methods ----

    private void navigateToConfigureStates() {
        vm.initNewScene();
        vm.sceneNameProperty().set("Test Scene");
        vm.goNext(); // -> SELECT_DEVICES
        vm.getAvailableDevices().getFirst().selectedProperty().set(true);
        vm.goNext(); // -> CONFIGURE_STATES
    }

    private void navigateToAssignArea() {
        navigateToConfigureStates();
        vm.goNext(); // -> ASSIGN_AREA
    }

    private void navigateToReview() {
        navigateToAssignArea();
        vm.goNext(); // -> REVIEW_SAVE
    }
}
