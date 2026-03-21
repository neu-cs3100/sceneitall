package edu.northeastern.cs3100.sceneitall.domain.port;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Port for time operations. Injectable for testability — tests can
 * provide a fixed clock instead of relying on system time.
 */
public interface TimeProvider {

    Instant now();

    ZonedDateTime zonedNow(ZoneId zone);

    /** Calculate sunrise time for a given date and location. */
    LocalTime sunrise(LocalDate date, double latitude, double longitude);

    /** Calculate sunset time for a given date and location. */
    LocalTime sunset(LocalDate date, double latitude, double longitude);
}
