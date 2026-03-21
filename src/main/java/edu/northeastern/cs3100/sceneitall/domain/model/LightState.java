package edu.northeastern.cs3100.sceneitall.domain.model;

/**
 * State of a light device.
 *
 * @param on         whether the light is on
 * @param brightness brightness level 0-100 (ignored for switched lights)
 * @param color      RGBW color as a hex string e.g. "#FF8800" (null for non-RGBW lights)
 */
public record LightState(boolean on, int brightness, String color) implements DeviceState {

    public static LightState switched(boolean on) {
        return new LightState(on, on ? 100 : 0, null);
    }

    public static LightState dimmable(boolean on, int brightness) {
        return new LightState(on, brightness, null);
    }

    public static LightState rgbw(boolean on, int brightness, String color) {
        return new LightState(on, brightness, color);
    }
}
