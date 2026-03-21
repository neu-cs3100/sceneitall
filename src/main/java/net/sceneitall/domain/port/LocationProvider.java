package net.sceneitall.domain.port;

/**
 * Port for geofencing / location awareness.
 */
public interface LocationProvider {

    /** Whether the user is currently within the "home" geofence. */
    boolean isUserHome();

    /** Home location coordinates for sunrise/sunset calculation. */
    double homeLatitude();

    double homeLongitude();
}
