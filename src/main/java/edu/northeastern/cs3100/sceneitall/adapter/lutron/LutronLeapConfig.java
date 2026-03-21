package edu.northeastern.cs3100.sceneitall.adapter.lutron;

import java.util.Objects;

/**
 * Configuration record for Lutron LEAP TLS connection.
 *
 * @param host        hostname or IP of the Lutron bridge
 * @param port        LEAP TLS port (typically 8081)
 * @param certPath    path to the client certificate file
 * @param keyPath     path to the client private key file
 * @param caPath      path to the CA certificate for verifying the bridge
 */
public record LutronLeapConfig(String host, int port, String certPath, String keyPath, String caPath) {

    public LutronLeapConfig {
        Objects.requireNonNull(host, "host must not be null");
        Objects.requireNonNull(certPath, "certPath must not be null");
        Objects.requireNonNull(keyPath, "keyPath must not be null");
        Objects.requireNonNull(caPath, "caPath must not be null");
        if (port <= 0 || port > 65535) {
            throw new IllegalArgumentException("Invalid port: " + port);
        }
    }

    /** Default LEAP port constructor. */
    public static LutronLeapConfig withDefaults(String host, String certPath, String keyPath, String caPath) {
        return new LutronLeapConfig(host, 8081, certPath, keyPath, caPath);
    }
}
