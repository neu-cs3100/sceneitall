package edu.northeastern.cs3100.sceneitall.adapter.homeassistant;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import edu.northeastern.cs3100.sceneitall.domain.model.Device;
import edu.northeastern.cs3100.sceneitall.domain.model.DeviceState;
import edu.northeastern.cs3100.sceneitall.domain.model.DeviceType;
import edu.northeastern.cs3100.sceneitall.domain.model.FanState;
import edu.northeastern.cs3100.sceneitall.domain.model.LightState;
import edu.northeastern.cs3100.sceneitall.domain.model.ShadeState;

/**
 * Maps Home Assistant entity JSON to domain Device/DeviceState objects and back.
 *
 * Supports entity types: light.*, fan.*, cover.* (shade).
 */
public class HomeAssistantEntityMapper {

    /**
     * Returns the HA domain from an entity_id, e.g., "light" from "light.living_room".
     */
    public String extractDomain(String entityId) {
        int dot = entityId.indexOf('.');
        return dot > 0 ? entityId.substring(0, dot) : entityId;
    }

    /**
     * Check whether an entity_id matches one of our supported domains.
     */
    public boolean isSupportedEntity(String entityId) {
        String domain = extractDomain(entityId);
        return "light".equals(domain) || "fan".equals(domain) || "cover".equals(domain);
    }

    /**
     * Map a Home Assistant state JSON object to a domain Device.
     */
    public Device toDevice(JsonObject stateJson) {
        String entityId = stateJson.get("entity_id").getAsString();
        String domain = extractDomain(entityId);

        // Use friendly_name attribute if available, otherwise derive from entity_id
        JsonObject attributes = stateJson.has("attributes")
                ? stateJson.getAsJsonObject("attributes") : new JsonObject();
        String friendlyName = attributes.has("friendly_name")
                ? attributes.get("friendly_name").getAsString()
                : entityId.replace(".", " ").replace("_", " ");

        DeviceType type = mapDomainToDeviceType(domain, attributes);
        Device device = new Device(entityId, friendlyName, type);
        device.setAvailable(!"unavailable".equals(stateJson.get("state").getAsString()));
        return device;
    }

    /**
     * Map a Home Assistant state JSON object to a domain DeviceState.
     */
    public DeviceState toDeviceState(JsonObject stateJson) {
        String entityId = stateJson.get("entity_id").getAsString();
        String domain = extractDomain(entityId);
        String state = stateJson.get("state").getAsString();
        JsonObject attributes = stateJson.has("attributes")
                ? stateJson.getAsJsonObject("attributes") : new JsonObject();

        return switch (domain) {
            case "light" -> toLightState(state, attributes);
            case "fan" -> toFanState(state, attributes);
            case "cover" -> toShadeState(state, attributes);
            default -> throw new IllegalArgumentException("Unsupported domain: " + domain);
        };
    }

    /**
     * Build the JSON body for a Home Assistant service call from a domain DeviceState.
     */
    public JsonObject toServiceCallBody(String entityId, DeviceState targetState) {
        JsonObject body = new JsonObject();
        body.addProperty("entity_id", entityId);

        switch (targetState) {
            case LightState light -> {
                if (light.on()) {
                    body.addProperty("brightness", (int) (light.brightness() * 2.55)); // 0-255 scale
                    if (light.color() != null) {
                        body.addProperty("color_name", light.color());
                    }
                }
            }
            case FanState fan -> {
                if (fan.on() && fan.speed() > 0) {
                    // Map 1-4 speed to percentage
                    body.addProperty("percentage", fan.speed() * 25);
                }
            }
            case ShadeState shade -> {
                body.addProperty("position", shade.position());
            }
        }
        return body;
    }

    /**
     * Determine the HA service to call for a given entity domain + target state.
     * Returns "{domain}/{service}", e.g., "light/turn_on".
     */
    public String resolveService(String entityId, DeviceState targetState) {
        String domain = extractDomain(entityId);
        return switch (targetState) {
            case LightState light -> light.on() ? domain + "/turn_on" : domain + "/turn_off";
            case FanState fan -> fan.on() ? domain + "/turn_on" : domain + "/turn_off";
            case ShadeState shade -> {
                if (shade.position() == 0) yield domain + "/close_cover";
                else if (shade.position() == 100) yield domain + "/open_cover";
                else yield domain + "/set_cover_position";
            }
        };
    }

    private DeviceType mapDomainToDeviceType(String domain, JsonObject attributes) {
        return switch (domain) {
            case "light" -> {
                // Detect light capabilities from attributes
                boolean hasBrightness = attributes.has("supported_color_modes")
                        && attributes.get("supported_color_modes").toString().contains("brightness");
                boolean hasColor = attributes.has("supported_color_modes")
                        && (attributes.get("supported_color_modes").toString().contains("rgb")
                        || attributes.get("supported_color_modes").toString().contains("rgbw"));
                if (hasColor) yield DeviceType.RGBW_LIGHT;
                if (hasBrightness) yield DeviceType.DIMMABLE_LIGHT;
                yield DeviceType.SWITCHED_LIGHT;
            }
            case "fan" -> DeviceType.FAN;
            case "cover" -> DeviceType.SHADE;
            default -> DeviceType.SWITCHED_LIGHT;
        };
    }

    private LightState toLightState(String state, JsonObject attributes) {
        boolean on = "on".equals(state);
        int brightness = 0;
        if (on && attributes.has("brightness")) {
            // HA brightness is 0-255
            brightness = (int) (attributes.get("brightness").getAsInt() / 2.55);
            brightness = Math.max(0, Math.min(100, brightness));
        } else if (on) {
            brightness = 100;
        }

        String color = null;
        if (attributes.has("rgb_color")) {
            JsonElement rgb = attributes.get("rgb_color");
            if (rgb.isJsonArray() && rgb.getAsJsonArray().size() >= 3) {
                int r = rgb.getAsJsonArray().get(0).getAsInt();
                int g = rgb.getAsJsonArray().get(1).getAsInt();
                int b = rgb.getAsJsonArray().get(2).getAsInt();
                color = "#%02X%02X%02X".formatted(r, g, b);
            }
        }

        return new LightState(on, brightness, color);
    }

    private FanState toFanState(String state, JsonObject attributes) {
        boolean on = "on".equals(state);
        int speed = 0;
        if (on && attributes.has("percentage")) {
            int pct = attributes.get("percentage").getAsInt();
            speed = Math.max(1, Math.min(4, pct / 25));
        } else if (on) {
            speed = 2; // default medium
        }
        return new FanState(on, speed);
    }

    private ShadeState toShadeState(String state, JsonObject attributes) {
        if (attributes.has("current_position")) {
            return new ShadeState(attributes.get("current_position").getAsInt());
        }
        // Fallback based on state string
        return switch (state) {
            case "open" -> ShadeState.open();
            case "closed" -> ShadeState.closed();
            default -> ShadeState.atPosition(50);
        };
    }
}
