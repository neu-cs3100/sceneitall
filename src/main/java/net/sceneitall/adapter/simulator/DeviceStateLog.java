package net.sceneitall.adapter.simulator;

import net.sceneitall.domain.model.DeviceState;
import net.sceneitall.domain.model.FanState;
import net.sceneitall.domain.model.LightState;
import net.sceneitall.domain.model.ShadeState;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Immutable log entry recording a device state change in the simulator.
 *
 * @param timestamp  when the state change occurred
 * @param deviceId   the device that changed
 * @param deviceName human-readable device name
 * @param oldState   previous state (null for initial load)
 * @param newState   the new state
 * @param source     what triggered the change (e.g., "command", "gui", "init")
 */
public record DeviceStateLog(
        Instant timestamp,
        String deviceId,
        String deviceName,
        DeviceState oldState,
        DeviceState newState,
        String source
) {

    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("HH:mm:ss.SSS").withZone(ZoneId.systemDefault());

    @Override
    public String toString() {
        String timeStr = TIME_FMT.format(timestamp);
        String oldStr = oldState == null ? "none" : formatState(oldState);
        String newStr = formatState(newState);
        return "[%s] %s (%s): %s -> %s [%s]".formatted(
                timeStr, deviceName, deviceId, oldStr, newStr, source);
    }

    /**
     * Produces a human-readable representation of a device state.
     */
    static String formatState(DeviceState state) {
        return switch (state) {
            case LightState l -> {
                if (!l.on()) yield "OFF";
                String base = "ON brightness=%d%%".formatted(l.brightness());
                yield l.color() != null ? base + " color=" + l.color() : base;
            }
            case FanState f -> f.on() ? "ON speed=%d".formatted(f.speed()) : "OFF";
            case ShadeState s -> "position=%d%%".formatted(s.position());
        };
    }
}
