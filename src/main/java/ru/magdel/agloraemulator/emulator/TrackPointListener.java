package ru.magdel.agloraemulator.emulator;

public interface TrackPointListener {

    void positionUpdate(DeviceTrackPoint trackPoint);

    default void positionUpdate(DeviceTrackPoint trackPoint, DeviceTrackPoint secondPoint) {
        positionUpdate(trackPoint);
    }

    default void positionUpdate(DeviceTrackPoint trackPoint, DeviceTrackPoint secondPoint, DeviceTrackPoint thirdPoint) {
        positionUpdate(trackPoint, secondPoint);
    }
}
