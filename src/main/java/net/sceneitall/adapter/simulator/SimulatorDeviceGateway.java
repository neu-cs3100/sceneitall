package net.sceneitall.adapter.simulator;

import net.sceneitall.domain.model.Device;
import net.sceneitall.domain.model.DeviceState;
import net.sceneitall.domain.port.DeviceGatewayPort;
import net.sceneitall.domain.port.DeviceStateListener;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * IoT device simulator that implements {@link DeviceGatewayPort}.
 * <p>
 * Loads device definitions from a JSON configuration file, maintains mutable
 * in-memory state, and logs every state change with timestamps. Designed to be
 * driven both programmatically (via {@link #sendCommand}) and from the
 * {@link SimulatorGui} (via {@link #applyStateFromGui}).
 * <p>
 * Thread-safe: all mutable state is guarded by synchronization on the
 * {@code states} map. Listener notification happens outside the lock.
 */
public class SimulatorDeviceGateway implements DeviceGatewayPort {

    private final Map<String, Device> devices = new LinkedHashMap<>();
    private final Map<String, DeviceState> states = new LinkedHashMap<>();
    private final List<DeviceStateListener> listeners = new CopyOnWriteArrayList<>();
    private final List<DeviceStateLog> logEntries = new CopyOnWriteArrayList<>();
    private final List<Consumer<DeviceStateLog>> logListeners = new CopyOnWriteArrayList<>();

    private final Path logFilePath;
    private PrintWriter logFileWriter;

    /**
     * Creates a simulator gateway using the default bundled configuration.
     */
    public SimulatorDeviceGateway() {
        this((Path) null);
    }

    /**
     * Creates a simulator gateway loading configuration from the given path.
     *
     * @param configPath path to a JSON config file, or null for the default config
     */
    public SimulatorDeviceGateway(Path configPath) {
        SimulatorConfig config = SimulatorConfig.load(configPath);
        this.logFilePath = resolveLogFilePath();
        openLogFile();
        loadConfig(config);
    }

    /**
     * Creates a simulator gateway from an already-parsed configuration.
     * Primarily useful for testing.
     */
    public SimulatorDeviceGateway(SimulatorConfig config) {
        this.logFilePath = resolveLogFilePath();
        openLogFile();
        loadConfig(config);
    }

    private void loadConfig(SimulatorConfig config) {
        for (var entry : config.entries()) {
            Device device = entry.device();
            DeviceState initialState = entry.initialState();
            devices.put(device.getId(), device);
            states.put(device.getId(), initialState);
            recordLog(device.getId(), device.getName(), null, initialState, "init");
        }
    }

    private Path resolveLogFilePath() {
        try {
            Path logDir = Path.of(System.getProperty("user.home"), ".sceneitall", "simulator");
            Files.createDirectories(logDir);
            return logDir.resolve("state-changes.log");
        } catch (IOException e) {
            // If we can't create the log directory, we'll just skip file logging
            return null;
        }
    }

    private void openLogFile() {
        if (logFilePath == null) return;
        try {
            logFileWriter = new PrintWriter(Files.newBufferedWriter(
                    logFilePath, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND));
        } catch (IOException e) {
            logFileWriter = null;
        }
    }

    // ── DeviceGatewayPort implementation ──────────────────────────────────

    @Override
    public CompletableFuture<List<Device>> discoverDevices() {
        synchronized (states) {
            return CompletableFuture.completedFuture(List.copyOf(devices.values()));
        }
    }

    @Override
    public CompletableFuture<DeviceState> queryState(String deviceId) {
        synchronized (states) {
            DeviceState state = states.get(deviceId);
            if (state == null) {
                return CompletableFuture.failedFuture(
                        new NoSuchElementException("Simulated device not found: " + deviceId));
            }
            return CompletableFuture.completedFuture(state);
        }
    }

    @Override
    public CompletableFuture<Void> sendCommand(String deviceId, DeviceState targetState) {
        return applyStateChange(deviceId, targetState, "command");
    }

    @Override
    public void subscribe(DeviceStateListener listener) {
        listeners.add(listener);
    }

    @Override
    public void unsubscribe(DeviceStateListener listener) {
        listeners.remove(listener);
    }

    // ── Simulator-specific API ────────────────────────────────────────────

    /**
     * Applies a state change initiated from the simulator GUI.
     * Goes through the same logging and notification path as {@link #sendCommand}.
     */
    public CompletableFuture<Void> applyStateFromGui(String deviceId, DeviceState targetState) {
        return applyStateChange(deviceId, targetState, "gui");
    }

    /**
     * Returns an unmodifiable snapshot of all devices.
     */
    public Map<String, Device> getAllDevices() {
        synchronized (states) {
            return Collections.unmodifiableMap(new LinkedHashMap<>(devices));
        }
    }

    /**
     * Returns an unmodifiable snapshot of all current states.
     */
    public Map<String, DeviceState> getAllStates() {
        synchronized (states) {
            return Collections.unmodifiableMap(new LinkedHashMap<>(states));
        }
    }

    /**
     * Returns an unmodifiable view of the log history.
     */
    public List<DeviceStateLog> getLogEntries() {
        return Collections.unmodifiableList(logEntries);
    }

    /**
     * Registers a listener that will be called for every new log entry.
     * Used by the GUI to display real-time log updates.
     */
    public void addLogListener(Consumer<DeviceStateLog> listener) {
        logListeners.add(listener);
    }

    /**
     * Removes a previously registered log listener.
     */
    public void removeLogListener(Consumer<DeviceStateLog> listener) {
        logListeners.remove(listener);
    }

    /**
     * Closes any open resources (log file writer).
     */
    public void close() {
        if (logFileWriter != null) {
            logFileWriter.flush();
            logFileWriter.close();
        }
    }

    // ── Internal ──────────────────────────────────────────────────────────

    private CompletableFuture<Void> applyStateChange(String deviceId, DeviceState targetState, String source) {
        DeviceState oldState;
        String deviceName;
        synchronized (states) {
            if (!devices.containsKey(deviceId)) {
                return CompletableFuture.failedFuture(
                        new NoSuchElementException("Simulated device not found: " + deviceId));
            }
            oldState = states.get(deviceId);
            states.put(deviceId, targetState);
            deviceName = devices.get(deviceId).getName();
        }

        recordLog(deviceId, deviceName, oldState, targetState, source);
        notifyListeners(deviceId, targetState);
        return CompletableFuture.completedFuture(null);
    }

    private void recordLog(String deviceId, String deviceName,
                           DeviceState oldState, DeviceState newState, String source) {
        var entry = new DeviceStateLog(Instant.now(), deviceId, deviceName, oldState, newState, source);
        logEntries.add(entry);

        // Write to log file
        if (logFileWriter != null) {
            logFileWriter.println(entry.toString());
            logFileWriter.flush();
        }

        // Notify log listeners
        for (var listener : logListeners) {
            listener.accept(entry);
        }
    }

    private void notifyListeners(String deviceId, DeviceState newState) {
        for (var listener : listeners) {
            listener.onStateChanged(deviceId, newState);
        }
    }
}
