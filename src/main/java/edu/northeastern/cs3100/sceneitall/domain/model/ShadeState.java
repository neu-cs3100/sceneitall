package edu.northeastern.cs3100.sceneitall.domain.model;

/**
 * State of a shade/blind device.
 *
 * @param position shade position 0 (fully closed) to 100 (fully open)
 */
public record ShadeState(int position) implements DeviceState {

    public ShadeState {
        if (position < 0 || position > 100) {
            throw new IllegalArgumentException("Shade position must be 0-100, got " + position);
        }
    }

    public static ShadeState closed() { return new ShadeState(0); }

    public static ShadeState open() { return new ShadeState(100); }

    public static ShadeState atPosition(int position) { return new ShadeState(position); }
}
