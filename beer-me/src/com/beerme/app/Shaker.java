package com.beerme.app;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

/** Accelerometer helper: a smoothed gravity vector plus a "the phone got shaken" callback. */
final class Shaker implements SensorEventListener {
    interface Listener { void onShake(); }

    private final SensorManager sm;
    private final Sensor sensor;
    private final Listener listener;
    /** Smoothed gravity in device coordinates (m/s^2). */
    volatile float gx = 0, gy = 9.81f, gz = 0;
    volatile boolean hasData;
    float threshold = 13f;
    int needed = 3;
    private long firstPeak, lastPeak, cooldownUntil;
    private int count;

    Shaker(Context c, Listener l) {
        sm = (SensorManager) c.getSystemService(Context.SENSOR_SERVICE);
        sensor = sm == null ? null : sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        listener = l;
    }

    boolean available() { return sensor != null; }

    void start() { if (sensor != null) sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME); }

    void stop() { if (sm != null) sm.unregisterListener(this); }

    @Override public void onSensorChanged(SensorEvent e) {
        float ax = e.values[0], ay = e.values[1], az = e.values[2];
        if (!hasData) { gx = ax; gy = ay; gz = az; hasData = true; }
        float k = 0.15f;
        gx += k * (ax - gx);
        gy += k * (ay - gy);
        gz += k * (az - gz);
        float lx = ax - gx, ly = ay - gy, lz = az - gz;
        float lin = (float) Math.sqrt(lx * lx + ly * ly + lz * lz);
        if (lin > threshold && listener != null) {
            long now = System.currentTimeMillis();
            if (now - lastPeak > 90) {
                if (now - firstPeak > 900) { firstPeak = now; count = 0; }
                count++;
                lastPeak = now;
                if (count >= needed && now > cooldownUntil) {
                    count = 0;
                    cooldownUntil = now + 1000;
                    listener.onShake();
                }
            }
        }
    }

    @Override public void onAccuracyChanged(Sensor s, int a) { }
}
