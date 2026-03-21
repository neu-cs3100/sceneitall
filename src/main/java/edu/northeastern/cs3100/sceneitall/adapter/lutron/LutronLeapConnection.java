package edu.northeastern.cs3100.sceneitall.adapter.lutron;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManagerFactory;
import java.io.BufferedReader;
import java.io.Closeable;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.Objects;

/**
 * Manages the TLS socket lifecycle for Lutron LEAP connections.
 * Sends and receives newline-delimited JSON messages over TLS.
 */
public class LutronLeapConnection implements Closeable {

    private final LutronLeapConfig config;
    private SSLSocket socket;
    private PrintWriter writer;
    private BufferedReader reader;
    private volatile boolean connected;

    public LutronLeapConnection(LutronLeapConfig config) {
        this.config = Objects.requireNonNull(config);
    }

    /**
     * Establish the TLS connection to the Lutron bridge.
     */
    public void connect() throws IOException {
        try {
            SSLContext sslContext = buildSSLContext();
            SSLSocketFactory factory = sslContext.getSocketFactory();
            socket = (SSLSocket) factory.createSocket(config.host(), config.port());
            socket.startHandshake();

            writer = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            connected = true;
        } catch (Exception e) {
            throw new IOException("Failed to connect to Lutron bridge at "
                    + config.host() + ":" + config.port(), e);
        }
    }

    /**
     * Send a JSON message (newline-terminated).
     */
    public void send(String jsonMessage) throws IOException {
        if (!connected || writer == null) {
            throw new IOException("Not connected to Lutron bridge");
        }
        writer.println(jsonMessage);
        writer.flush();
    }

    /**
     * Read a single JSON response line. Blocks until data is available.
     */
    public String receive() throws IOException {
        if (!connected || reader == null) {
            throw new IOException("Not connected to Lutron bridge");
        }
        String line = reader.readLine();
        if (line == null) {
            connected = false;
            throw new IOException("Connection closed by Lutron bridge");
        }
        return line;
    }

    /**
     * Send a message and wait for the response.
     */
    public String sendAndReceive(String jsonMessage) throws IOException {
        send(jsonMessage);
        return receive();
    }

    public boolean isConnected() {
        return connected && socket != null && !socket.isClosed();
    }

    @Override
    public void close() throws IOException {
        connected = false;
        if (writer != null) {
            writer.close();
        }
        if (reader != null) {
            reader.close();
        }
        if (socket != null && !socket.isClosed()) {
            socket.close();
        }
    }

    private SSLContext buildSSLContext() throws Exception {
        // Load client certificate and key
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        try (FileInputStream fis = new FileInputStream(config.certPath())) {
            keyStore.load(fis, "".toCharArray());
        }
        KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(keyStore, "".toCharArray());

        // Load CA certificate for bridge verification
        KeyStore trustStore = KeyStore.getInstance(KeyStore.getDefaultType());
        trustStore.load(null, null);
        try (FileInputStream fis = new FileInputStream(config.caPath())) {
            var certFactory = java.security.cert.CertificateFactory.getInstance("X.509");
            var caCert = certFactory.generateCertificate(fis);
            trustStore.setCertificateEntry("lutron-ca", caCert);
        }
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(trustStore);

        SSLContext sslContext = SSLContext.getInstance("TLS");
        sslContext.init(kmf.getKeyManagers(), tmf.getTrustManagers(), null);
        return sslContext;
    }
}
