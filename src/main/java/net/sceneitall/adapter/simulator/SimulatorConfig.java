package net.sceneitall.adapter.simulator;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.sceneitall.domain.model.*;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads simulator device configuration from a JSON file.
 * <p>
 * Each device entry specifies an id, name, type, areaId, and initial state.
 * The state format varies by device type (light, fan, shade).
 */
public final class SimulatorConfig {

    private final List<DeviceEntry> entries;

    private SimulatorConfig(List<DeviceEntry> entries) {
        this.entries = List.copyOf(entries);
    }

    /**
     * A parsed device entry containing the device model object and its initial state.
     */
    public record DeviceEntry(Device device, DeviceState initialState) {}

    /**
     * Returns the list of device entries loaded from the configuration.
     */
    public List<DeviceEntry> entries() {
        return entries;
    }

    /**
     * Loads configuration from a file path. If the path is null, loads the
     * bundled default-devices.json from the classpath.
     *
     * @param configPath path to a JSON config file, or null for the default
     * @return parsed configuration
     * @throws SimulatorConfigException if the config cannot be read or parsed
     */
    public static SimulatorConfig load(Path configPath) {
        if (configPath == null) {
            return loadDefault();
        }
        try (Reader reader = Files.newBufferedReader(configPath, StandardCharsets.UTF_8)) {
            return parse(reader);
        } catch (IOException e) {
            throw new SimulatorConfigException("Failed to read config file: " + configPath, e);
        }
    }

    /**
     * Loads the bundled default device configuration from the classpath.
     */
    public static SimulatorConfig loadDefault() {
        try (InputStream is = SimulatorConfig.class.getResourceAsStream(
                "/net/sceneitall/simulator/default-devices.json")) {
            if (is == null) {
                throw new SimulatorConfigException("Default devices config not found on classpath");
            }
            return parse(new InputStreamReader(is, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new SimulatorConfigException("Failed to read default config", e);
        }
    }

    /**
     * Loads configuration from a JSON string (useful for testing).
     */
    public static SimulatorConfig fromJson(String json) {
        return parse(new java.io.StringReader(json));
    }

    private static SimulatorConfig parse(Reader reader) {
        JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
        JsonArray devicesArray = root.getAsJsonArray("devices");
        if (devicesArray == null) {
            throw new SimulatorConfigException("Config JSON missing 'devices' array");
        }

        List<DeviceEntry> entries = new ArrayList<>();
        for (JsonElement elem : devicesArray) {
            entries.add(parseDeviceEntry(elem.getAsJsonObject()));
        }
        return new SimulatorConfig(entries);
    }

    private static DeviceEntry parseDeviceEntry(JsonObject obj) {
        String id = requireString(obj, "id");
        String name = requireString(obj, "name");
        String typeStr = requireString(obj, "type");
        String areaId = obj.has("areaId") ? obj.get("areaId").getAsString() : null;

        DeviceType type;
        try {
            type = DeviceType.valueOf(typeStr);
        } catch (IllegalArgumentException e) {
            throw new SimulatorConfigException("Unknown device type: " + typeStr);
        }

        JsonObject stateObj = obj.getAsJsonObject("state");
        if (stateObj == null) {
            throw new SimulatorConfigException("Device '%s' missing 'state' object".formatted(id));
        }

        DeviceState state = parseState(id, type, stateObj);

        Device device = new Device(id, name, type);
        if (areaId != null) {
            device.setAreaId(areaId);
        }

        return new DeviceEntry(device, state);
    }

    private static DeviceState parseState(String deviceId, DeviceType type, JsonObject stateObj) {
        String stateType = stateObj.has("type") ? stateObj.get("type").getAsString() : null;

        return switch (type) {
            case SWITCHED_LIGHT, DIMMABLE_LIGHT, RGBW_LIGHT -> {
                boolean on = stateObj.has("on") && stateObj.get("on").getAsBoolean();
                int brightness = stateObj.has("brightness") ? stateObj.get("brightness").getAsInt() : 0;
                String color = stateObj.has("color") && !stateObj.get("color").isJsonNull()
                        ? stateObj.get("color").getAsString() : null;
                yield new LightState(on, brightness, color);
            }
            case FAN -> {
                boolean on = stateObj.has("on") && stateObj.get("on").getAsBoolean();
                int speed = stateObj.has("speed") ? stateObj.get("speed").getAsInt() : 0;
                yield new FanState(on, speed);
            }
            case SHADE -> {
                int position = stateObj.has("position") ? stateObj.get("position").getAsInt() : 0;
                yield new ShadeState(position);
            }
        };
    }

    private static String requireString(JsonObject obj, String field) {
        if (!obj.has(field) || obj.get(field).isJsonNull()) {
            throw new SimulatorConfigException("Missing required field: " + field);
        }
        return obj.get(field).getAsString();
    }

    /**
     * Exception thrown when simulator configuration cannot be loaded or parsed.
     */
    public static class SimulatorConfigException extends RuntimeException {
        public SimulatorConfigException(String message) {
            super(message);
        }

        public SimulatorConfigException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
