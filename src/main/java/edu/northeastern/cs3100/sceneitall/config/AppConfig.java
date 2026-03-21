package edu.northeastern.cs3100.sceneitall.config;

import edu.northeastern.cs3100.sceneitall.adapter.inmemory.*;
import edu.northeastern.cs3100.sceneitall.domain.port.*;
import edu.northeastern.cs3100.sceneitall.domain.service.*;

/**
 * Composition root: wires ports to adapters and creates services.
 * This is where hexagonal architecture becomes concrete — the single place
 * that decides which adapter implementations to use.
 */
public class AppConfig {

    private final AdapterType adapterType;

    // Ports
    private DeviceGatewayPort deviceGateway;
    private AreaRepository areaRepository;
    private SceneRepository sceneRepository;
    private AutomationRepository automationRepository;

    // Services
    private DeviceService deviceService;
    private AreaService areaService;
    private SceneService sceneService;
    private AutomationService automationService;

    public AppConfig(AdapterType adapterType) {
        this.adapterType = adapterType;
        wireAdapters();
        wireServices();
    }

    private void wireAdapters() {
        switch (adapterType) {
            case IN_MEMORY -> {
                deviceGateway = new InMemoryDeviceGateway();
                areaRepository = new InMemoryAreaRepository();
                sceneRepository = new InMemorySceneRepository();
                automationRepository = new InMemoryAutomationRepository();
            }
            case HOME_ASSISTANT -> {
                // TODO: HomeAssistantDeviceGateway + JSON repositories
                throw new UnsupportedOperationException("Home Assistant adapter not yet implemented");
            }
            case LUTRON -> {
                // TODO: LutronLeapDeviceGateway + JSON repositories
                throw new UnsupportedOperationException("Lutron LEAP adapter not yet implemented");
            }
        }
    }

    private void wireServices() {
        deviceService = new DeviceService(deviceGateway, areaRepository);
        areaService = new AreaService(areaRepository);
        sceneService = new SceneService(sceneRepository, areaRepository, deviceGateway);
        automationService = new AutomationService(automationRepository, null, null); // TODO: TimeProvider, LocationProvider
    }

    public DeviceGatewayPort deviceGateway() { return deviceGateway; }
    public AreaRepository areaRepository() { return areaRepository; }
    public SceneRepository sceneRepository() { return sceneRepository; }
    public AutomationRepository automationRepository() { return automationRepository; }

    public DeviceService deviceService() { return deviceService; }
    public AreaService areaService() { return areaService; }
    public SceneService sceneService() { return sceneService; }
    public AutomationService automationService() { return automationService; }
}
