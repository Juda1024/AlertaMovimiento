package com.example.alertamovimiento.model;

// Guardamos los valores del momento de mayor intensidad de cada movimiento.
public final class Evento {
    public enum Tipo { FUERTE, POSIBLE_CAIDA }

    public final long fechaHora;
    public final float x, y, z;
    public final double intensidad;
    public final Tipo tipo;

    public Evento(long fechaHora, float x, float y, float z,
                  double intensidad, Tipo tipo) {
        this.fechaHora = fechaHora;
        this.x = x;
        this.y = y;
        this.z = z;
        this.intensidad = intensidad;
        this.tipo = tipo;
    }
}
