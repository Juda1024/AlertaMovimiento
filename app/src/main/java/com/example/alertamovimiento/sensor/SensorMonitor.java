package com.example.alertamovimiento.sensor;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

// Esta clase se encarga únicamente de leer el acelerómetro real.
public final class SensorMonitor implements SensorEventListener {
    public interface Listener {
        void recibirLectura(float x, float y, float z, long tiempoSensor);
    }

    private final SensorManager manager;
    private final Sensor acelerometro;
    private final Listener listener;
    private boolean activo;

    public SensorMonitor(Context contexto, Listener listener) {
        manager = (SensorManager) contexto.getSystemService(Context.SENSOR_SERVICE);
        acelerometro = manager == null ? null : manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        this.listener = listener;
    }

    // Android devuelve null cuando no encuentra este sensor. No necesitamos pedir un permiso.
    public boolean disponible() {
        return acelerometro != null;
    }

    // Lo consultamos para mostrar la ficha del sensor, sin iniciar la lectura.
    public Sensor obtenerSensor() {
        return acelerometro;
    }

    public boolean estaActivo() {
        return activo;
    }

    public boolean iniciar() {
        if (activo) return true;
        if (!disponible()) return false;
        // Leemos con mayor frecuencia para captar mejor los cambios bruscos.
        activo = manager.registerListener(this, acelerometro, SensorManager.SENSOR_DELAY_GAME);
        return activo;
    }

    public void detener() {
        activo = false;
        if (manager != null) manager.unregisterListener(this);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!activo || event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) return;
        listener.recibirLectura(event.values[0], event.values[1], event.values[2], event.timestamp);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No necesitamos cambiar la configuración cuando varía la precisión.
    }
}
