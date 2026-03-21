package edu.northeastern.cs3100.sceneitall.adapter.homeassistant;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import edu.northeastern.cs3100.sceneitall.domain.model.Device;
import edu.northeastern.cs3100.sceneitall.domain.model.DeviceState;
import edu.northeastern.cs3100.sceneitall.domain.port.DeviceGatewayPort;
import edu.northeastern.cs3100.sceneitall.domain.port.DeviceStateListener;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * DeviceGatewayPort implementation for Home Assistant REST API.
 * Uses java.net.http.HttpClient for HTTP calls and Gson for JSON parsing.
 */
public class HomeAssistantDeviceGateway implements DeviceGatewayPort {

    private final HomeAssistantConfig config;
    private final HttpClient httpClient;
    private final HomeAssistantEntityMapper mapper;
    private final Gson gson;
    private final List<DeviceStateListener> listeners = new CopyOnWriteArrayList<>();

    public HomeAssistantDeviceGateway(HomeAssistantConfig config) {
        this(config, HttpClient.newHttpClient(), new HomeAssistantEntityMapper());
    }

    /**
     * Constructor with injectable HttpClient for testing.
     */
    public HomeAssistantDeviceGateway(HomeAssistantConfig config, HttpClient httpClient,
                                       HomeAssistantEntityMapper mapper) {
        this.config = Objects.requireNonNull(config);
        this.httpClient = Objects.requireNonNull(httpClient);
        this.mapper = Objects.requireNonNull(mapper);
        this.gson = new Gson();
    }

    @Override
    public CompletableFuture<List<Device>> discoverDevices() {
        HttpRequest request = buildGet("/api/states");
        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() != 200) {
                        throw new RuntimeException("HA API returned status " + response.statusCode());
                    }
                    JsonArray states = JsonParser.parseString(response.body()).getAsJsonArray();
                    List<Device> devices = new ArrayList<>();
                    for (JsonElement element : states) {
                        JsonObject stateObj = element.getAsJsonObject();
                        String entityId = stateObj.get("entity_id").getAsString();
                        if (mapper.isSupportedEntity(entityId)) {
                            devices.add(mapper.toDevice(stateObj));
                        }
                    }
                    return devices;
                });
    }

    @Override
    public CompletableFuture<DeviceState> queryState(String deviceId) {
        Objects.requireNonNull(deviceId);
        HttpRequest request = buildGet("/api/states/" + deviceId);
        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() != 200) {
                        throw new RuntimeException("HA API returned status " + response.statusCode()
                                + " for entity " + deviceId);
                    }
                    JsonObject stateObj = JsonParser.parseString(response.body()).getAsJsonObject();
                    return mapper.toDeviceState(stateObj);
                });
    }

    @Override
    public CompletableFuture<Void> sendCommand(String deviceId, DeviceState targetState) {
        Objects.requireNonNull(deviceId);
        Objects.requireNonNull(targetState);

        String service = mapper.resolveService(deviceId, targetState);
        JsonObject body = mapper.toServiceCallBody(deviceId, targetState);
        String jsonBody = gson.toJson(body);

        HttpRequest request = buildPost("/api/services/" + service, jsonBody);
        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenAccept(response -> {
                    if (response.statusCode() != 200) {
                        throw new RuntimeException("HA API service call returned status "
                                + response.statusCode());
                    }
                    // Notify listeners of the state change
                    for (DeviceStateListener listener : listeners) {
                        listener.onStateChanged(deviceId, targetState);
                    }
                });
    }

    @Override
    public void subscribe(DeviceStateListener listener) {
        listeners.add(Objects.requireNonNull(listener));
    }

    @Override
    public void unsubscribe(DeviceStateListener listener) {
        listeners.remove(listener);
    }

    private HttpRequest buildGet(String path) {
        return HttpRequest.newBuilder()
                .uri(URI.create(config.baseUrl() + path))
                .header("Authorization", "Bearer " + config.bearerToken())
                .header("Content-Type", "application/json")
                .GET()
                .build();
    }

    private HttpRequest buildPost(String path, String jsonBody) {
        return HttpRequest.newBuilder()
                .uri(URI.create(config.baseUrl() + path))
                .header("Authorization", "Bearer " + config.bearerToken())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
    }
}
