package com.example.alertamovimiento.data;

import com.example.alertamovimiento.model.Evento;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

// Guardamos el historial en el teléfono, sin necesitar una base de datos.
public final class EventoStorage {
    private static final String ARCHIVO = "alerta_movimiento";
    private static final String CLAVE = "eventos";
    private final SharedPreferences preferencias;
    private boolean errorLectura;

    public EventoStorage(Context contexto) {
        preferencias = contexto.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE);
    }

    public List<Evento> recuperar() {
        List<Evento> eventos = new ArrayList<>();
        errorLectura = false;
        try {
            JSONArray datos = new JSONArray(preferencias.getString(CLAVE, "[]"));
            for (int i = 0; i < datos.length(); i++) {
                try {
                    JSONObject item = datos.getJSONObject(i);
                    eventos.add(new Evento(item.getLong("fechaHora"),
                            (float) item.getDouble("x"), (float) item.getDouble("y"),
                            (float) item.getDouble("z"), item.getDouble("intensidad"),
                            Evento.Tipo.valueOf(item.getString("tipo"))));
                } catch (JSONException | IllegalArgumentException e) {
                    // Si un registro está dañado, conservamos los demás que se puedan leer.
                    errorLectura = true;
                    Log.w("EventoStorage", "No se pudo recuperar un evento", e);
                }
            }
        } catch (JSONException | ClassCastException e) {
            errorLectura = true;
            Log.w("EventoStorage", "No se pudo recuperar el historial", e);
        }
        return eventos;
    }

    public boolean huboErrorLectura() {
        return errorLectura;
    }

    public boolean limpiar() {
        // Quitamos solo el historial. Usamos commit para comprobar si se guardó el cambio.
        return preferencias.edit().remove(CLAVE).commit();
    }

    public boolean guardar(List<Evento> eventos) {
        try {
            JSONArray datos = new JSONArray();
            for (Evento evento : eventos) {
                JSONObject item = new JSONObject();
                item.put("fechaHora", evento.fechaHora);
                item.put("x", (double) evento.x);
                item.put("y", (double) evento.y);
                item.put("z", (double) evento.z);
                item.put("intensidad", evento.intensidad);
                item.put("tipo", evento.tipo.name());
                datos.put(item);
            }
            // Reemplazamos el JSON completo para guardar también los cambios del mismo evento.
            // apply actualiza las preferencias en memoria y escribe en disco sin bloquear la interfaz.
            preferencias.edit().putString(CLAVE, datos.toString()).apply();
            return true;
        } catch (JSONException e) {
            Log.e("EventoStorage", "No se pudo convertir el historial a JSON", e);
            return false;
        }
    }
}
