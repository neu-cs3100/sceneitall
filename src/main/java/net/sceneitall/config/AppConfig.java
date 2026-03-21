package net.sceneitall.config;

import javafx.application.Platform;
import net.sceneitall.adapter.homeassistant.HomeAssistantConfig;
import net.sceneitall.adapter.homeassistant.HomeAssistantDeviceGateway;
import net.sceneitall.adapter.inmemory.*;
import net.sceneitall.adapter.lutron.LutronLeapConfig;
import net.sceneitall.adapter.lutron.LutronLeapConnection;
import net.sceneitall.adapter.lutron.LutronLeapDeviceGateway;
import net.sceneitall.adapter.simulator.SimulatorDeviceGateway;
import net.sceneitall.adapter.simulator.SimulatorGui;
import net.sceneitall.domain.port.*;
import net.sceneitall.domain.service.*;

import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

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
    private TimeProvider timeProvider;
    private LocationProvider locationProvider;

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
        // Shared ports used by all adapter types
        areaRepository = new InMemoryAreaRepository();
        sceneRepository = new InMemorySceneRepository();
        automationRepository = new InMemoryAutomationRepository();

        // Default TimeProvider using system clock
        timeProvider = new SystemTimeProvider();

        // Default LocationProvider (demo location: Boston)
        locationProvider = new DefaultLocationProvider();

        switch (adapterType) {
            case IN_MEMORY -> {
                deviceGateway = new InMemoryDeviceGateway();
            }
            case HOME_ASSISTANT -> {
                String baseUrl = System.getProperty("sceneitall.ha.url", "http://homeassistant.local:8123");
                String token = System.getProperty("sceneitall.ha.token", "");
                HomeAssistantConfig haConfig = new HomeAssistantConfig(baseUrl, token);
                deviceGateway = new HomeAssistantDeviceGateway(haConfig);
            }
            case LUTRON -> {
                String host = System.getProperty("sceneitall.lutron.host", "192.168.1.100");
                int port = Integer.parseInt(System.getProperty("sceneitall.lutron.port", "8081"));
                String certPath = System.getProperty("sceneitall.lutron.cert", "lutron-cert.p12");
                String keyPath = System.getProperty("sceneitall.lutron.key", "lutron-key.pem");
                String caPath = System.getProperty("sceneitall.lutron.ca", "lutron-ca.crt");
                LutronLeapConfig lutronConfig = new LutronLeapConfig(host, port, certPath, keyPath, caPath);
                LutronLeapConnection connection = new LutronLeapConnection(lutronConfig);
                deviceGateway = new LutronLeapDeviceGateway(connection);
            }
            case SIMULATOR -> {
                String configPathStr = System.getProperty("sceneitall.simulator.config");
                Path configPath = configPathStr != null ? Path.of(configPathStr) : null;
                var simGateway = new SimulatorDeviceGateway(configPath);
                deviceGateway = simGateway;
                // Open simulator GUI on JavaFX thread
                Platform.runLater(() -> new SimulatorGui(simGateway).show());
            }
        }
    }

    private void wireServices() {
        deviceService = new DeviceService(deviceGateway, areaRepository);
        areaService = new AreaService(areaRepository);
        sceneService = new SceneService(sceneRepository, areaRepository, deviceGateway);
        automationService = new AutomationService(automationRepository, timeProvider, locationProvider);
    }

    public DeviceGatewayPort deviceGateway() { return deviceGateway; }
    public AreaRepository areaRepository() { return areaRepository; }
    public SceneRepository sceneRepository() { return sceneRepository; }
    public AutomationRepository automationRepository() { return automationRepository; }

    public DeviceService deviceService() { return deviceService; }
    public AreaService areaService() { return areaService; }
    public SceneService sceneService() { return sceneService; }
    public AutomationService automationService() { return automationService; }

    /**
     * System clock TimeProvider implementation.
     */
    private static class SystemTimeProvider implements TimeProvider {
        @Override
        public Instant now() { return Instant.now(); }

        @Override
        public ZonedDateTime zonedNow(ZoneId zone) { return ZonedDateTime.now(zone); }

        @Override
        public LocalTime sunrise(LocalDate date, double latitude, double longitude) {
            // Simplified sunrise calculation (approximate for demo)
            // Real implementation would use a solar position algorithm
            return LocalTime.of(6, 30);
        }

        @Override
        public LocalTime sunset(LocalDate date, double latitude, double longitude) {
            // Simplified sunset calculation (approximate for demo)
            return LocalTime.of(18, 30);
        }
    }

    /**
     * Default location provider (Boston, MA for demo purposes).
     */
    private static class DefaultLocationProvider implements LocationProvider {
        @Override
        public boolean isUserHome() { return true; }

        @Override
        public double homeLatitude() { return 42.3601; }

        @Override
        public double homeLongitude() { return -71.0589; }
    }
}
