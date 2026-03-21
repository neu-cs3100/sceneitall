package edu.northeastern.cs3100.sceneitall.adapter.inmemory;

import edu.northeastern.cs3100.sceneitall.domain.model.*;
import edu.northeastern.cs3100.sceneitall.domain.port.SceneRepository;

import java.util.*;

/**
 * In-memory scene repository, pre-populated with sample scenes.
 */
public class InMemorySceneRepository implements SceneRepository {

    private final Map<String, Scene> scenes = new LinkedHashMap<>();
    private final List<AreaScene> areaScenes = new ArrayList<>();

    public InMemorySceneRepository() {
        populateDefaultScenes();
    }

    private void populateDefaultScenes() {
        // Movie Night: dim lights, close shades, fan off
        var movieNight = new Scene("movie-night", "Movie Night");
        movieNight.addDeviceState(new DeviceTargetState("lr-light-1", LightState.dimmable(true, 20)));
        movieNight.addDeviceState(new DeviceTargetState("lr-light-2", LightState.rgbw(true, 15, "#4B0082")));
        movieNight.addDeviceState(new DeviceTargetState("lr-light-3", LightState.switched(false)));
        movieNight.addDeviceState(new DeviceTargetState("lr-fan-1", FanState.off()));
        movieNight.addDeviceState(new DeviceTargetState("lr-shade-1", ShadeState.closed()));
        movieNight.addDeviceState(new DeviceTargetState("lr-shade-2", ShadeState.closed()));
        scenes.put(movieNight.getId(), movieNight);
        areaScenes.add(new AreaScene("living-room", "movie-night", false));

        // Good Morning: lights on, shades open
        var goodMorning = new Scene("good-morning", "Good Morning");
        goodMorning.addDeviceState(new DeviceTargetState("br-light-1", LightState.dimmable(true, 70)));
        goodMorning.addDeviceState(new DeviceTargetState("br-shade-1", ShadeState.open()));
        goodMorning.addDeviceState(new DeviceTargetState("kt-light-1", LightState.dimmable(true, 100)));
        scenes.put(goodMorning.getId(), goodMorning);

        // Nighttime: everything off (cascades to all areas)
        var nighttime = new Scene("nighttime", "Nighttime");
        nighttime.addDeviceState(new DeviceTargetState("lr-light-1", LightState.dimmable(false, 0)));
        nighttime.addDeviceState(new DeviceTargetState("lr-light-2", LightState.rgbw(false, 0, null)));
        nighttime.addDeviceState(new DeviceTargetState("lr-light-3", LightState.switched(false)));
        nighttime.addDeviceState(new DeviceTargetState("lr-fan-1", FanState.off()));
        nighttime.addDeviceState(new DeviceTargetState("br-light-1", LightState.dimmable(false, 0)));
        nighttime.addDeviceState(new DeviceTargetState("br-light-2", LightState.rgbw(false, 0, null)));
        nighttime.addDeviceState(new DeviceTargetState("br-fan-1", FanState.off()));
        scenes.put(nighttime.getId(), nighttime);
        areaScenes.add(new AreaScene("home", "nighttime", true));

        // Focus Mode: office lights bright, shades half
        var focusMode = new Scene("focus-mode", "Focus Mode");
        focusMode.addDeviceState(new DeviceTargetState("of-light-1", LightState.dimmable(true, 100)));
        focusMode.addDeviceState(new DeviceTargetState("of-light-2", LightState.rgbw(true, 50, "#4169E1")));
        focusMode.addDeviceState(new DeviceTargetState("of-shade-1", ShadeState.atPosition(50)));
        scenes.put(focusMode.getId(), focusMode);
        areaScenes.add(new AreaScene("office", "focus-mode", false));
    }

    @Override
    public List<Scene> findAllScenes() {
        return List.copyOf(scenes.values());
    }

    @Override
    public Optional<Scene> findSceneById(String id) {
        return Optional.ofNullable(scenes.get(id));
    }

    @Override
    public Scene saveScene(Scene scene) {
        scenes.put(scene.getId(), scene);
        return scene;
    }

    @Override
    public void deleteScene(String id) {
        scenes.remove(id);
        areaScenes.removeIf(as -> as.sceneId().equals(id));
    }

    @Override
    public List<AreaScene> findAreaScenesByAreaId(String areaId) {
        return areaScenes.stream()
                .filter(as -> as.areaId().equals(areaId))
                .toList();
    }

    @Override
    public AreaScene saveAreaScene(AreaScene areaScene) {
        areaScenes.removeIf(as ->
                as.areaId().equals(areaScene.areaId()) && as.sceneId().equals(areaScene.sceneId()));
        areaScenes.add(areaScene);
        return areaScene;
    }

    @Override
    public void deleteAreaScene(String areaId, String sceneId) {
        areaScenes.removeIf(as -> as.areaId().equals(areaId) && as.sceneId().equals(sceneId));
    }
}
