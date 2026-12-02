package com.example.alertamovimiento.sensor;

import com.example.alertamovimiento.model.Evento;

// Separamos el cálculo del sensor para poder probarlo sin un teléfono.
public final class MovimientoDetector {
    public static final double UMBRAL_FUERTE = 4.0;
    public static final double UMBRAL_CAIDA = 9.0;
    private static final double GRAVEDAD = 9.81;
    private static final double UMBRAL_ESTABLE = 2.0;
    private static final long TIEMPO_ESTABLE_NS = 600_000_000L;

    public enum Estado { NORMAL, FUERTE, POSIBLE_CAIDA }

    public interface Listener {
        void nuevoEvento(Evento evento);
        void actualizarEvento(Evento evento);
    }

    private final Listener listener;
    private Evento eventoActual;
    private long estableDesde = -1;

    public MovimientoDetector(Listener listener) {
        this.listener = listener;
    }

    public static double calcularIntensidad(float x, float y, float z) {
        // En reposo la magnitud suele estar cerca de 9.81 por la gravedad.
        // La diferencia absoluta es una estimación sencilla del movimiento.
        double magnitud = Math.sqrt((double) x * x + (double) y * y + (double) z * z);
        return Math.abs(magnitud - GRAVEDAD);
    }

    public static Estado clasificar(double intensidad) {
        if (intensidad >= UMBRAL_CAIDA) return Estado.POSIBLE_CAIDA;
        if (intensidad >= UMBRAL_FUERTE) return Estado.FUERTE;
        return Estado.NORMAL;
    }

    public void procesar(float x, float y, float z, long tiempoSensor, long fechaHora) {
        double intensidad = calcularIntensidad(x, y, z);
        Estado estado = clasificar(intensidad);

        if (eventoActual == null) {
            // Solo registramos algo cuando se supera el primer umbral.
            if (estado != Estado.NORMAL) {
                eventoActual = crearEvento(x, y, z, intensidad, fechaHora, estado);
                listener.nuevoEvento(eventoActual);
            }
            return;
        }

        // Si el mismo movimiento se vuelve más fuerte, actualizamos su pico.
        // Así no perdemos una posible caída ni creamos una alerta duplicada.
        if (estado != Estado.NORMAL && intensidad > eventoActual.intensidad) {
            eventoActual = crearEvento(x, y, z, intensidad, fechaHora, estado);
            listener.actualizarEvento(eventoActual);
        }

        // Pedimos 600 ms seguidos de estabilidad para aceptar otro movimiento.
        // El umbral de estabilidad es menor al de alerta para evitar repeticiones.
        if (intensidad <= UMBRAL_ESTABLE) {
            if (estableDesde == -1) estableDesde = tiempoSensor;
            if (tiempoSensor - estableDesde >= TIEMPO_ESTABLE_NS) reiniciar();
        } else {
            estableDesde = -1;
        }
    }

    private Evento crearEvento(float x, float y, float z, double intensidad,
                               long fechaHora, Estado estado) {
        Evento.Tipo tipo = estado == Estado.POSIBLE_CAIDA
                ? Evento.Tipo.POSIBLE_CAIDA : Evento.Tipo.FUERTE;
        return new Evento(fechaHora, x, y, z, intensidad, tipo);
    }

    public void reiniciar() {
        // Al detener o iniciar de nuevo, no arrastramos un movimiento anterior.
        eventoActual = null;
        estableDesde = -1;
    }
}
