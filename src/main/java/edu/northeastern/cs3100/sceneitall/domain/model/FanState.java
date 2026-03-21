package edu.northeastern.cs3100.sceneitall.domain.model;

/**
 * State of a fan device.
 *
 * @param on    whether the fan is on
 * @param speed fan speed 1-4 (0 when off)
 */
public record FanState(boolean on, int speed) implements DeviceState {

    public FanState {
        if (speed < 0 || speed > 4) {
            throw new IllegalArgumentException("Fan speed must be 0-4, got " + speed);
        }
    }

    public static FanState off() { return new FanState(false, 0); }

    public static FanState atSpeed(int speed) { return new FanState(true, speed); }
}
