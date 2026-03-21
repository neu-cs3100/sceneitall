package edu.northeastern.cs3100.sceneitall.adapter.homeassistant;

import java.util.Objects;

/**
 * Configuration record for Home Assistant REST API connection.
 *
 * @param baseUrl     Home Assistant base URL, e.g., "http://homeassistant.local:8123"
 * @param bearerToken Long-lived access token for authentication
 */
public record HomeAssistantConfig(String baseUrl, String bearerToken) {

    public HomeAssistantConfig {
        Objects.requireNonNull(baseUrl, "baseUrl must not be null");
        Objects.requireNonNull(bearerToken, "bearerToken must not be null");
        // Strip trailing slash for consistent URL building
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
    }
}
