package edu.northeastern.cs3100.sceneitall.adapter.lutron;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import edu.northeastern.cs3100.sceneitall.domain.model.Device;
import edu.northeastern.cs3100.sceneitall.domain.model.DeviceState;
import edu.northeastern.cs3100.sceneitall.domain.model.DeviceType;
import edu.northeastern.cs3100.sceneitall.domain.model.LightState;
import edu.northeastern.cs3100.sceneitall.domain.model.ShadeState;

import java.util.ArrayList;
import java.util.List;

/**
 * Maps Lutron LEAP zone/device JSON responses to domain objects.
 *
 * Lutron devices are organized by zones. Each zone has a device category
 * (e.g., "Dimmer", "Switch", "Shade") and a zone ID used for commands.
 */
public class LutronDeviceMapper {

    /**
     * Map a Lutron device list response body to domain Device objects.
     * Expected format: { "Devices": [ { "href": "/device/1", "Name": "...", ... }, ... ] }
     */
    public List<Device> toDevices(JsonObject responseBody) {
        List<Device> devices = new ArrayList<>();

        if (responseBody == null || !responseBody.has("Devices")) {
            return devices;
        }

        JsonArray deviceArray = responseBody.getAsJsonArray("Devices");
        for (JsonElement element : deviceArray) {
            JsonObject deviceJson = element.getAsJsonObject();
            Device device = toDevice(deviceJson);
            if (device != null) {
                devices.add(device);
            }
        }
        return devices;
    }

    /**
     * Map a single Lutron device JSON to a domain Device.
     */
    public Device toDevice(JsonObject deviceJson) {
        if (deviceJson == null) return null;

        String href = deviceJson.has("href") ? deviceJson.get("href").getAsString() : null;
        String name = deviceJson.has("Name") ? deviceJson.get("Name").getAsString() : "Unknown";
        String deviceType = deviceJson.has("DeviceType")
                ? deviceJson.get("DeviceType").getAsString() : "";

        // Extract ID from href (e.g., "/device/5" -> "lutron-5")
        String id = extractId(href, "lutron-device-");

        DeviceType type = mapLutronDeviceType(deviceType);
        Device device = new Device(id, name, type);
        device.setAvailable(true);

        // Extract area association if present
        if (deviceJson.has("AssociatedArea") && deviceJson.get("AssociatedArea").isJsonObject()) {
            JsonObject area = deviceJson.getAsJsonObject("AssociatedArea");
            if (area.has("href")) {
                device.setAreaId(extractId(area.get("href").getAsString(), "lutron-area-"));
            }
        }

        return device;
    }

    /**
     * Map zone list response to domain Devices (alternative discovery path).
     * Expected format: { "Zones": [ { "href": "/zone/1", "Name": "...", "Category": {...} }, ... ] }
     */
    public List<Device> toDevicesFromZones(JsonObject responseBody) {
        List<Device> devices = new ArrayList<>();

        if (responseBody == null || !responseBody.has("Zones")) {
            return devices;
        }

        JsonArray zoneArray = responseBody.getAsJsonArray("Zones");
        for (JsonElement element : zoneArray) {
            JsonObject zoneJson = element.getAsJsonObject();
            String href = zoneJson.has("href") ? zoneJson.get("href").getAsString() : null;
            String name = zoneJson.has("Name") ? zoneJson.get("Name").getAsString() : "Unknown Zone";

            String categoryType = "";
            if (zoneJson.has("Category") && zoneJson.get("Category").isJsonObject()) {
                JsonObject category = zoneJson.getAsJsonObject("Category");
                categoryType = category.has("Type") ? category.get("Type").getAsString() : "";
            }

            String id = extractId(href, "lutron-zone-");
            DeviceType type = mapLutronCategoryType(categoryType);
            Device device = new Device(id, name, type);
            device.setAvailable(true);
            devices.add(device);
        }
        return devices;
    }

    /**
     * Map a Lutron zone status response to a domain DeviceState.
     * Expected format: { "ZoneStatus": { "Level": 75, "Zone": { "href": "/zone/1" } } }
     */
    public DeviceState toDeviceState(JsonObject statusBody, DeviceType deviceType) {
        int level = 0;
        if (statusBody != null && statusBody.has("ZoneStatus")) {
            JsonObject zoneStatus = statusBody.getAsJsonObject("ZoneStatus");
            if (zoneStatus.has("Level")) {
                level = zoneStatus.get("Level").getAsInt();
            }
        }

        return switch (deviceType) {
            case SWITCHED_LIGHT -> LightState.switched(level > 0);
            case DIMMABLE_LIGHT -> LightState.dimmable(level > 0, level);
            case RGBW_LIGHT -> LightState.rgbw(level > 0, level, null);
            case FAN -> new edu.northeastern.cs3100.sceneitall.domain.model.FanState(
                    level > 0, level > 0 ? Math.max(1, Math.min(4, level / 25)) : 0);
            case SHADE -> ShadeState.atPosition(level);
        };
    }

    /**
     * Convert a DeviceState to a Lutron LEAP level (0-100).
     */
    public int toLeapLevel(DeviceState state) {
        return switch (state) {
            case LightState light -> light.on() ? light.brightness() : 0;
            case edu.northeastern.cs3100.sceneitall.domain.model.FanState fan ->
                    fan.on() ? fan.speed() * 25 : 0;
            case ShadeState shade -> shade.position();
        };
    }

    /**
     * Extract a Lutron zone number from a device ID (e.g., "lutron-zone-5" -> 5).
     */
    public int extractZoneNumber(String deviceId) {
        if (deviceId.startsWith("lutron-zone-")) {
            return Integer.parseInt(deviceId.substring("lutron-zone-".length()));
        }
        if (deviceId.startsWith("lutron-device-")) {
            return Integer.parseInt(deviceId.substring("lutron-device-".length()));
        }
        throw new IllegalArgumentException("Cannot extract zone number from: " + deviceId);
    }

    private String extractId(String href, String prefix) {
        if (href == null) return prefix + "unknown";
        int lastSlash = href.lastIndexOf('/');
        String numPart = lastSlash >= 0 ? href.substring(lastSlash + 1) : href;
        return prefix + numPart;
    }

    private DeviceType mapLutronDeviceType(String lutronType) {
        if (lutronType == null) return DeviceType.SWITCHED_LIGHT;
        return switch (lutronType.toLowerCase()) {
            case "dimmer", "walldimmer", "plugindimmer" -> DeviceType.DIMMABLE_LIGHT;
            case "switch", "wallswitch" -> DeviceType.SWITCHED_LIGHT;
            case "shade", "roller", "blind" -> DeviceType.SHADE;
            case "fan", "ceilingfan" -> DeviceType.FAN;
            default -> DeviceType.DIMMABLE_LIGHT;
        };
    }

    private DeviceType mapLutronCategoryType(String categoryType) {
        if (categoryType == null || categoryType.isEmpty()) return DeviceType.DIMMABLE_LIGHT;
        return switch (categoryType.toLowerCase()) {
            case "dimmed" -> DeviceType.DIMMABLE_LIGHT;
            case "switched" -> DeviceType.SWITCHED_LIGHT;
            case "shade", "horizontalsheer", "roller" -> DeviceType.SHADE;
            case "fan", "fanspeed" -> DeviceType.FAN;
            default -> DeviceType.DIMMABLE_LIGHT;
        };
    }
}
