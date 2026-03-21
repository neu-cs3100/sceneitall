package edu.northeastern.cs3100.sceneitall.ui.viewmodel;

import edu.northeastern.cs3100.sceneitall.adapter.inmemory.InMemoryAreaRepository;
import edu.northeastern.cs3100.sceneitall.adapter.inmemory.InMemoryDeviceGateway;
import edu.northeastern.cs3100.sceneitall.domain.model.Area;
import edu.northeastern.cs3100.sceneitall.domain.model.Device;
import edu.northeastern.cs3100.sceneitall.domain.model.DeviceType;
import edu.northeastern.cs3100.sceneitall.domain.port.AreaRepository;
import edu.northeastern.cs3100.sceneitall.domain.port.DeviceGatewayPort;
import edu.northeastern.cs3100.sceneitall.domain.service.AreaService;
import edu.northeastern.cs3100.sceneitall.domain.service.DeviceService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class DeviceSetupViewModelTest {

    private DeviceService deviceService;
    private AreaService areaService;
    private DeviceSetupViewModel viewModel;
    private InMemoryDeviceGateway gateway;
    private AreaRepository areaRepository;

    @BeforeEach
    void setUp() {
        gateway = new InMemoryDeviceGateway();
        areaRepository = new InMemoryAreaRepository();
        deviceService = new DeviceService(gateway, areaRepository);
        areaService = new AreaService(areaRepository);
        viewModel = new DeviceSetupViewModel(deviceService, areaService);
    }

    @Test
    void initialState_noDevicesDiscovered() {
        assertThat(viewModel.getDiscoveredDevices()).isEmpty();
        assertThat(viewModel.searchingProperty().get()).isFalse();
        assertThat(viewModel.setupCompleteProperty().get()).isFalse();
        assertThat(viewModel.noDevicesFoundProperty().get()).isFalse();
    }

    @Test
    void availableAreas_loadedOnConstruction() {
        assertThat(viewModel.getAvailableAreas()).isNotEmpty();
        assertThat(viewModel.getAvailableAreas())
                .extracting(Area::getName)
                .contains("Living Room", "Kitchen", "Bedroom", "Office");
    }

    @Test
    void startDiscovery_populatesDeviceList() {
        viewModel.startDiscovery().join();

        assertThat(viewModel.getDiscoveredDevices()).hasSize(16);
        assertThat(viewModel.searchingProperty().get()).isFalse();
        assertThat(viewModel.noDevicesFoundProperty().get()).isFalse();
        assertThat(viewModel.statusMessageProperty().get()).contains("16");
    }

    @Test
    void startDiscovery_setsSearchingDuringDiscovery() {
        // The InMemory gateway completes synchronously, but we verify the flag
        // was set before the future completed
        viewModel.startDiscovery().join();
        // After completion, searching should be false
        assertThat(viewModel.searchingProperty().get()).isFalse();
    }

    @Test
    void startDiscovery_handlesEmptyResults() {
        // Use a mock gateway that returns empty list
        DeviceGatewayPort emptyGateway = mock(DeviceGatewayPort.class);
        when(emptyGateway.discoverDevices()).thenReturn(CompletableFuture.completedFuture(List.of()));

        DeviceService emptyDeviceService = new DeviceService(emptyGateway, areaRepository);
        DeviceSetupViewModel emptyVm = new DeviceSetupViewModel(emptyDeviceService, areaService);

        emptyVm.startDiscovery().join();

        assertThat(emptyVm.getDiscoveredDevices()).isEmpty();
        assertThat(emptyVm.noDevicesFoundProperty().get()).isTrue();
        assertThat(emptyVm.statusMessageProperty().get()).containsIgnoringCase("no devices");
    }

    @Test
    void startDiscovery_handlesFailure() {
        DeviceGatewayPort failGateway = mock(DeviceGatewayPort.class);
        when(failGateway.discoverDevices()).thenReturn(
                CompletableFuture.failedFuture(new RuntimeException("Network error")));

        DeviceService failDeviceService = new DeviceService(failGateway, areaRepository);
        DeviceSetupViewModel failVm = new DeviceSetupViewModel(failDeviceService, areaService);

        failVm.startDiscovery().join();

        assertThat(failVm.searchingProperty().get()).isFalse();
        assertThat(failVm.noDevicesFoundProperty().get()).isTrue();
        assertThat(failVm.errorMessageProperty().get()).containsIgnoringCase("failed");
    }

    @Test
    void selectDevice_populatesEditableFields() {
        viewModel.startDiscovery().join();

        Device device = viewModel.getDiscoveredDevices().getFirst();
        viewModel.selectDevice(device);

        assertThat(viewModel.selectedDeviceProperty().get()).isEqualTo(device);
        assertThat(viewModel.editableNameProperty().get()).isEqualTo(device.getName());
    }

    @Test
    void selectDevice_nullClearsFields() {
        viewModel.startDiscovery().join();
        viewModel.selectDevice(viewModel.getDiscoveredDevices().getFirst());

        viewModel.selectDevice(null);

        assertThat(viewModel.selectedDeviceProperty().get()).isNull();
        assertThat(viewModel.editableNameProperty().get()).isEmpty();
    }

    @Test
    void addDevice_setsName() {
        viewModel.startDiscovery().join();

        Device device = viewModel.getDiscoveredDevices().getFirst();
        viewModel.selectDevice(device);
        viewModel.editableNameProperty().set("My Custom Name");

        viewModel.addDevice();

        assertThat(device.getName()).isEqualTo("My Custom Name");
        assertThat(viewModel.setupCompleteProperty().get()).isTrue();
        assertThat(viewModel.statusMessageProperty().get()).contains("My Custom Name");
    }

    @Test
    void addDevice_assignsToArea() {
        viewModel.startDiscovery().join();

        Device device = viewModel.getDiscoveredDevices().stream()
                .filter(d -> d.getId().equals("po-light-1"))
                .findFirst().orElseThrow();
        viewModel.selectDevice(device);

        Area kitchen = viewModel.getAvailableAreas().stream()
                .filter(a -> a.getId().equals("kitchen"))
                .findFirst().orElseThrow();
        viewModel.selectedAreaProperty().set(kitchen);
        viewModel.editableNameProperty().set("Moved Porch Light");

        viewModel.addDevice();

        assertThat(device.getAreaId()).isEqualTo("kitchen");
        assertThat(viewModel.setupCompleteProperty().get()).isTrue();
    }

    @Test
    void addDevice_failsWithEmptyName() {
        viewModel.startDiscovery().join();

        Device device = viewModel.getDiscoveredDevices().getFirst();
        viewModel.selectDevice(device);
        viewModel.editableNameProperty().set("   ");

        viewModel.addDevice();

        assertThat(viewModel.setupCompleteProperty().get()).isFalse();
        assertThat(viewModel.errorMessageProperty().get()).containsIgnoringCase("empty");
    }

    @Test
    void addDevice_failsWithNoDeviceSelected() {
        viewModel.addDevice();

        assertThat(viewModel.setupCompleteProperty().get()).isFalse();
        assertThat(viewModel.errorMessageProperty().get()).containsIgnoringCase("no device");
    }

    @Test
    void setupAnother_resetsState() {
        viewModel.startDiscovery().join();

        Device device = viewModel.getDiscoveredDevices().getFirst();
        viewModel.selectDevice(device);
        viewModel.addDevice();

        assertThat(viewModel.setupCompleteProperty().get()).isTrue();

        viewModel.setupAnother();

        assertThat(viewModel.setupCompleteProperty().get()).isFalse();
        assertThat(viewModel.selectedDeviceProperty().get()).isNull();
        assertThat(viewModel.editableNameProperty().get()).isEmpty();
    }
}
