package ru.magdel.agloraemulator.emulator;

import com.fazecast.jSerialComm.SerialPort;
import ru.magdel.agloraemulator.util.MapUtil;

import javax.swing.*;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

public class AgloraClient implements TrackPointListener {
    private static final String CONNECTED_DEVICE_ID = "PCEmulator";
    private static final String SECOND_DEVICE_ID = "PB9GLX23001";
    private static final String THIRD_DEVICE_ID = "PB9GLX23003";
    private static final int CONNECTED_DEVICE_BATTERY = 77;
    private static final long DEVICE_INFO_INTERVAL_NANOS = TimeUnit.SECONDS.toNanos(3);
    private static final double DEVICE_LATITUDE_OFFSET = Math.toDegrees(300.0 / 6_371_000.0);

    private final DeviceTrackPoint trackStartPoint;
    private volatile TrackUpdate lastTrackUpdate;
    private final Runnable daemon;
    private Thread thrd;
    private volatile boolean stopped;

    private record TrackUpdate(DeviceTrackPoint firstPoint, DeviceTrackPoint secondPoint, DeviceTrackPoint thirdPoint) {
    }

    public AgloraClient(final String comPort, final String deviceId,
                        final JLabel jStatus,
                        JCheckBox cbCompact, DeviceTrackPoint trackStartPoint) {
        this.trackStartPoint = trackStartPoint;
        daemon = new Runnable() {

            public void run() {
                try {
                    SwingUtilities.invokeAndWait(() -> jStatus.setText("Preparing..."));
                    try {

                        var portArray = SerialPort.getCommPorts();
                        var portList = List.of(portArray);
                        System.out.println("COM PORTS: " + portList.stream().map(SerialPort::getSystemPortName).toList());

                        Optional<SerialPort> portOpt = portList.stream().filter(port -> port.getSystemPortName().equals(comPort)).findFirst();
                        if (portOpt.isEmpty()) {
                            SwingUtilities.invokeAndWait(() -> jStatus.setText("Port not found, ports are:" + portList));
                            return;
                        }
                        var port = portOpt.get();

                        while (!stopped) {
                            Thread.sleep(1000);
                            SwingUtilities.invokeLater(() -> jStatus.setText("Connecting..."));
                            Thread.sleep(100);
                            try {
                                if (!port.openPort()) {
                                    throw new IOException("Not opened port");
                                }
                                try (OutputStream os = port.getOutputStream()) {
                                    SwingUtilities.invokeLater(() -> jStatus.setText("Connected"));
                                    sendUpdates(os, deviceId, jStatus, cbCompact);
                                } finally {
                                    port.closePort();
                                }

                            } catch (IOException ee) {
                                final Exception e = ee;
                                SwingUtilities.invokeLater(() -> jStatus.setText(e.getMessage()));
                            }
                        }
                    } finally {
                        SwingUtilities.invokeLater(() -> jStatus.setText("Finished"));
                    }
                } catch (InvocationTargetException ex) {
                    System.out.println(ex.getMessage());
                } catch (InterruptedException ex) {
                    SwingUtilities.invokeLater(() -> jStatus.setText("Interrupted"));
                }
            }
        };
    }

    private void sendUpdates(OutputStream os, String deviceId, JLabel jStatus, JCheckBox cbCompact)
            throws IOException, InterruptedException {
        TrackUpdate lastSentUpdate = lastTrackUpdate;
        long lastDeviceInfoTime = System.nanoTime();
        boolean sending = false;
        while (!stopped) {
            long now = System.nanoTime();
            boolean sendDeviceInfo = now - lastDeviceInfoTime >= DEVICE_INFO_INTERVAL_NANOS;
            if (sendDeviceInfo) {
                sendLine(os, createDeviceInfoString(trackStartPoint, Instant.now()));
                lastDeviceInfoTime = now;
            }

            TrackUpdate update = lastTrackUpdate;
            boolean sendPoint = update != null && update != lastSentUpdate;
            if (sendPoint) {
                boolean compact = cbCompact.isSelected();
                sendLine(os, createAgloraString(update.firstPoint(), deviceId, compact));
                if (update.secondPoint() != null) {
                    sendLine(os, createAgloraString(update.secondPoint(), SECOND_DEVICE_ID, compact));
                }
                if (update.thirdPoint() != null) {
                    sendLine(os, createAgloraString(update.thirdPoint(), THIRD_DEVICE_ID, compact));
                }
                lastSentUpdate = update;
            }

            if (!sending && (sendDeviceInfo || sendPoint)) {
                SwingUtilities.invokeLater(() -> jStatus.setText("Sending..."));
                sending = true;
            }
            Thread.sleep(100);
        }
    }

    private static void sendLine(OutputStream os, String data) throws IOException {
        System.out.print(data);
        os.write(data.getBytes(StandardCharsets.US_ASCII));
        os.flush();
    }

    static String createDeviceInfoString(DeviceTrackPoint trackStartPoint, Instant fixTime) {
        double latitude = trackStartPoint.getLat() + DEVICE_LATITUDE_OFFSET;
        double longitude = trackStartPoint.getLon();
        if (latitude > 90.0) {
            latitude = 180.0 - latitude;
            longitude += longitude < 0.0 ? 180.0 : -180.0;
        }

        return String.format(Locale.ROOT, "AGLoRaM&ver=2.0&dn=%s&db=%d&a=%.6f&o=%.6f&t=%s\r\n",
                CONNECTED_DEVICE_ID, CONNECTED_DEVICE_BATTERY, latitude, longitude,
                fixTime.truncatedTo(ChronoUnit.SECONDS));
    }

    static String createAgloraString(DeviceTrackPoint pointToSend, String deviceId, boolean compactProtocolVersion) {
        if (compactProtocolVersion) {
            String data = "AGLoRaN&ver=2.0";
            data += "&n=" + deviceId;
            data += "&a=" + MapUtil.coordRound5(pointToSend.getLat());
            data += "&o=" + MapUtil.coordRound5(pointToSend.getLon());
            data += "&s=" + MapUtil.speedRound1(pointToSend.getSpd());
            data += "&h=" + pointToSend.getAlt();
            data += "&c=" + ((int) pointToSend.getCrs());
            data += "&dn=" + CONNECTED_DEVICE_ID;
            data += "&db=" + CONNECTED_DEVICE_BATTERY;
            data += "&b=33";
            data += "&t=" + DateTimeFormatter.ISO_DATE_TIME.format(
                    Instant.ofEpochMilli(pointToSend.getTime()).atOffset(ZoneOffset.UTC)
                            .truncatedTo(ChronoUnit.SECONDS)
            );
            data += "&sat=12\r\n";
            return data;
        }
        String data = "AGLoRa-newpoint&ver=1.0";
        data += "&name=" + deviceId;
        data += "&lat=" + MapUtil.coordRound5(pointToSend.getLat());
        data += "&lon=" + MapUtil.coordRound5(pointToSend.getLon());
        data += "&spd=" + MapUtil.speedRound1(pointToSend.getSpd());
        data += "&alt=" + pointToSend.getAlt();
        data += "&crs=" + ((int) pointToSend.getCrs());
        data += "&bat=60";
        data += "&tbat=70";
        data += "&timestamp=" + DateTimeFormatter.ISO_DATE_TIME.format(
                Instant.ofEpochMilli(pointToSend.getTime()).atOffset(ZoneOffset.UTC)
                        .truncatedTo(ChronoUnit.SECONDS)
        );
        data += "&sat=12\r\n";
        return data;
    }

    @Override
    public void positionUpdate(DeviceTrackPoint trackPoint) {
        positionUpdate(trackPoint, null);
    }

    @Override
    public void positionUpdate(DeviceTrackPoint trackPoint, DeviceTrackPoint secondPoint) {
        positionUpdate(trackPoint, secondPoint, null);
    }

    @Override
    public void positionUpdate(DeviceTrackPoint trackPoint, DeviceTrackPoint secondPoint, DeviceTrackPoint thirdPoint) {
        lastTrackUpdate = trackPoint == null ? null : new TrackUpdate(trackPoint, secondPoint, thirdPoint);
    }

    public void start() {
        thrd = new Thread(daemon);
        thrd.setName("Aglora Sender");
        thrd.setDaemon(true);
        thrd.start();
    }

    public void stop() {
        stopped = true;
        thrd.interrupt();
    }
}
