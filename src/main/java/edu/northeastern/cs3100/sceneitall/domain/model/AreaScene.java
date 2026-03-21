package edu.northeastern.cs3100.sceneitall.domain.model;

import java.util.Objects;

/**
 * Associates a Scene with an Area. When activated with cascade=true,
 * the scene also activates in nested child areas that have a scene
 * with the same name.
 */
public record AreaScene(String areaId, String sceneId, boolean cascade) {

    public AreaScene {
        Objects.requireNonNull(areaId);
        Objects.requireNonNull(sceneId);
    }
}
