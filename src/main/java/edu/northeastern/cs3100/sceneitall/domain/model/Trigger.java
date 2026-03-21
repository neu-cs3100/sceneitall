package edu.northeastern.cs3100.sceneitall.domain.model;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.util.Set;

/**
 * Sealed interface for automation triggers.
 */
public sealed interface Trigger {

    /** Fires at a specific time on specified days. */
    record TimeTrigger(LocalTime time, Set<DayOfWeek> days) implements Trigger {
        public TimeTrigger {
            java.util.Objects.requireNonNull(time);
            days = Set.copyOf(days);
        }
    }

    /** Fires at sunset (with optional offset, e.g., 30 min before). */
    record SunsetTrigger(Duration offset) implements Trigger {
        public SunsetTrigger {
            java.util.Objects.requireNonNull(offset);
        }

        public static SunsetTrigger atSunset() { return new SunsetTrigger(Duration.ZERO); }
    }

    /** Fires at sunrise (with optional offset). */
    record SunriseTrigger(Duration offset) implements Trigger {
        public SunriseTrigger {
            java.util.Objects.requireNonNull(offset);
        }

        public static SunriseTrigger atSunrise() { return new SunriseTrigger(Duration.ZERO); }
    }

    /** Fires when user arrives at or leaves home. */
    record GeofenceTrigger(GeofenceEvent event) implements Trigger {
        public enum GeofenceEvent { ARRIVE, LEAVE }
    }
}
