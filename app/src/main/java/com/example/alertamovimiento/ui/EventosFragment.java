package com.example.alertamovimiento.ui;

import com.example.alertamovimiento.MainActivity;
import com.example.alertamovimiento.R;
import com.example.alertamovimiento.model.Evento;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import android.widget.Spinner;
import android.widget.Button;
import android.widget.ImageView;
import android.content.res.ColorStateList;
import android.widget.ListView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class EventosFragment extends Fragment {
    private ArrayAdapter<Evento> adaptador;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup contenedor,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_eventos, contenedor, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(vista, savedInstanceState);
        ListView lista = vista.findViewById(R.id.lista_eventos);
        lista.setEmptyView(vista.findViewById(R.id.eventos_vacio));

        // Usamos el mismo diseño para cada evento y diferenciamos los tipos por color.
        adaptador = new ArrayAdapter<Evento>(requireContext(), R.layout.item_evento, new ArrayList<>()) {
            @NonNull
            @Override
            public View getView(int posicion, @Nullable View reciclada, @NonNull ViewGroup padre) {
                View fila = reciclada == null ? LayoutInflater.from(getContext())
                        .inflate(R.layout.item_evento, padre, false) : reciclada;
                Evento evento = getItem(posicion);
                if (evento == null) return fila;
                TextView tipo = fila.findViewById(R.id.item_tipo);
                tipo.setText(nombreTipo(evento));
                tipo.setTextColor(ContextCompat.getColor(getContext(), evento.tipo == Evento.Tipo.POSIBLE_CAIDA
                        ? R.color.alerta_rojo : R.color.alerta_ambar));
                // El color del icono ayuda a reconocer el tipo sin depender solo del texto.
                ImageView icono = fila.findViewById(R.id.item_icono);
                boolean caida = evento.tipo == Evento.Tipo.POSIBLE_CAIDA;
                icono.setBackgroundResource(caida ? R.drawable.fondo_rojo : R.drawable.fondo_ambar);
                icono.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(getContext(),
                        caida ? R.color.alerta_rojo : R.color.alerta_ambar)));
                ((TextView) fila.findViewById(R.id.item_fecha)).setText(fecha(evento));
                ((TextView) fila.findViewById(R.id.item_intensidad)).setText(
                        getString(R.string.intensidad_evento, evento.intensidad));
                return fila;
            }
        };
        lista.setAdapter(adaptador);
        lista.setOnItemClickListener((padre, fila, posicion, id) -> {
            Evento evento = adaptador.getItem(posicion);
            if (evento != null) mostrarDetalle(evento);
        });
        MainActivity actividad = (MainActivity) requireActivity();
        Spinner filtro = vista.findViewById(R.id.filtro_eventos);
        // El filtro solo cambia lo que vemos. No elimina ni modifica el historial guardado.
        String[] opciones = {getString(R.string.filtro_todos), getString(R.string.filtro_fuertes),
                getString(R.string.filtro_caidas)};
        ArrayAdapter<String> opcionesAdapter = new ArrayAdapter<>(requireContext(), R.layout.item_filtro, opciones);
        opcionesAdapter.setDropDownViewResource(R.layout.item_filtro);
        filtro.setAdapter(opcionesAdapter);
        filtro.setSelection(actividad.getFiltroEventos());
        filtro.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> padre, View item, int posicion, long id) {
                actividad.cambiarFiltroEventos(posicion);
                actualizar();
            }
            @Override
            public void onNothingSelected(AdapterView<?> padre) { }
        });
        // Si el filtro está vacío, podemos volver a todos; si no hay historial, abrir Sensor.
        vista.findViewById(R.id.accion_vacio).setOnClickListener(v -> {
            if (actividad.getFiltroEventos() != 0) filtro.setSelection(0);
            else actividad.irAPestana(R.id.nav_sensor);
        });
        vista.findViewById(R.id.boton_limpiar).setOnClickListener(v -> confirmarLimpieza(filtro));
        actualizar();
    }

    // Pedimos confirmación porque los eventos borrados no se pueden recuperar desde la app.
    private void confirmarLimpieza(Spinner filtro) {
        MainActivity actividad = (MainActivity) requireActivity();
        if (actividad.monitoreoActivo() || actividad.totalEventos() == 0) return;
        AlertDialog dialogo = new AlertDialog.Builder(requireContext())
                .setTitle(R.string.confirmar_limpiar_titulo)
                .setMessage(R.string.confirmar_limpiar_mensaje)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.eliminar_todo, (d, cual) -> {
                    // Después de borrar volvemos al filtro Todos, aunque antes hubiera otro seleccionado.
                    if (actividad.limpiarHistorial()) filtro.setSelection(0);
                })
                .create();
        dialogo.show();
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(
                ContextCompat.getColor(requireContext(), R.color.alerta_rojo));
        dialogo.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(
                ContextCompat.getColor(requireContext(), R.color.primario));
    }

    public void actualizarBotonLimpiar() {
        View vista = getView();
        if (vista == null) return;
        MainActivity actividad = (MainActivity) requireActivity();
        boolean activo = actividad.monitoreoActivo();
        boolean hayEventos = actividad.totalEventos() > 0;
        // No dejamos borrar mientras el sensor puede estar actualizando un evento.
        vista.findViewById(R.id.boton_limpiar).setEnabled(hayEventos && !activo);
        vista.findViewById(R.id.aviso_limpiar).setVisibility(hayEventos && activo ? View.VISIBLE : View.GONE);
    }

    public void actualizar() {
        View vista = getView();
        if (vista == null || adaptador == null) return;
        MainActivity actividad = (MainActivity) requireActivity();
        List<Evento> historial = actividad.obtenerEventos();
        List<Evento> eventos = new ArrayList<>();
        int filtro = actividad.getFiltroEventos();
        // Conservamos el orden original y mostramos únicamente el tipo elegido.
        for (Evento evento : historial) {
            if (filtro == 0 || (filtro == 1 && evento.tipo == Evento.Tipo.FUERTE)
                    || (filtro == 2 && evento.tipo == Evento.Tipo.POSIBLE_CAIDA)) {
                eventos.add(evento);
            }
        }
        boolean filtrado = filtro != 0;
        ((TextView) vista.findViewById(R.id.titulo_vacio)).setText(filtrado
                ? R.string.sin_eventos_tipo : R.string.eventos_vacio);
        ((TextView) vista.findViewById(R.id.descripcion_vacio)).setText(filtrado
                ? R.string.sin_eventos_tipo_descripcion : R.string.eventos_vacio_descripcion);
        ((Button) vista.findViewById(R.id.accion_vacio)).setText(filtrado
                ? R.string.ver_todos : R.string.ir_sensor_titulo);
        // Actualizamos la lista existente en lugar de crear otro adaptador cada vez.
        adaptador.setNotifyOnChange(false);
        adaptador.clear();
        adaptador.addAll(eventos);
        adaptador.notifyDataSetChanged();
        ((TextView) vista.findViewById(R.id.total_eventos)).setText(
                filtrado ? getString(R.string.total_filtrado, eventos.size(), historial.size())
                        : getString(R.string.total_eventos, eventos.size()));
        actualizarBotonLimpiar();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        adaptador = null;
    }

    private String nombreTipo(Evento evento) {
        return getString(evento.tipo == Evento.Tipo.POSIBLE_CAIDA ? R.string.posible_caida : R.string.movimiento_fuerte);
    }

    private String fecha(Evento evento) {
        return DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM).format(new Date(evento.fechaHora));
    }

    private void mostrarDetalle(Evento evento) {
        String datos = getString(R.string.detalle_evento, fecha(evento), evento.x, evento.y, evento.z, evento.intensidad);
        new AlertDialog.Builder(requireContext())
                .setTitle(nombreTipo(evento))
                .setMessage(datos)
                .setPositiveButton(R.string.cerrar, (dialogo, cual) -> dialogo.dismiss())
                .show();
    }
}
