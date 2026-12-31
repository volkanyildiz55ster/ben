package com.volkanyildiz.asistan;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

/** Telefonun eğimini -1..1 arası iki değere çevirir (izin gerektirmez). */
final class Tilt implements SensorEventListener {
    interface Listener { void tilt(float x, float y); }

    private final SensorManager manager;
    private final Listener listener;
    private final float[] base = new float[2], smooth = new float[2];
    private boolean first = true, running;

    Tilt(Context c, Listener listener) {
        manager = (SensorManager) c.getSystemService(Context.SENSOR_SERVICE);
        this.listener = listener;
    }

    void start() {
        Sensor s = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (s == null || running) return;
        first = true;
        running = manager.registerListener(this, s, SensorManager.SENSOR_DELAY_UI);
    }

    void stop() {
        if (running) manager.unregisterListener(this);
        running = false;
        listener.tilt(0, 0);
    }

    public void onSensorChanged(SensorEvent e) {
        if (first) { base[0] = e.values[0]; base[1] = e.values[1]; smooth[0] = smooth[1] = 0; first = false; }
        for (int i = 0; i < 2; i++) {
            // Merkez yavaşça telefonun tutuluş açısına kayar
            base[i] += (e.values[i] - base[i]) * .01f;
            float v = Math.max(-1, Math.min(1, (e.values[i] - base[i]) / 4f));
            smooth[i] += (v - smooth[i]) * .25f;
        }
        listener.tilt(smooth[0], smooth[1]);
    }

    public void onAccuracyChanged(Sensor sensor, int accuracy) { }
}
