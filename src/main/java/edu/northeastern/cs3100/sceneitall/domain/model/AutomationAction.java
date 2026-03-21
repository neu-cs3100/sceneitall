package edu.northeastern.cs3100.sceneitall.domain.model;

import java.util.Objects;

/**
 * Sealed interface for actions an automation rule can perform.
 */
public sealed interface AutomationAction {

    /** Activate a scene (optionally in an area with cascade). */
    record ActivateScene(String sceneId, String areaId, boolean cascade) implements AutomationAction {
        public ActivateScene {
            Objects.requireNonNull(sceneId);
        }
    }

    /** Control a specific device. */
    record ControlDevice(String deviceId, DeviceState targetState) implements AutomationAction {
        public ControlDevice {
            Objects.requireNonNull(deviceId);
            Objects.requireNonNull(targetState);
        }
    }

    /** Turn off all devices in an area. */
    record TurnOffArea(String areaId) implements AutomationAction {
        public TurnOffArea {
            Objects.requireNonNull(areaId);
        }
    }
}
