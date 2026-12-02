package com.example.alertamovimiento.ui;

import com.example.alertamovimiento.MainActivity;
import com.example.alertamovimiento.R;
import com.example.alertamovimiento.model.Evento;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.core.content.ContextCompat;

public class InicioFragment extends Fragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup contenedor,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_inicio, contenedor, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(vista, savedInstanceState);
        MainActivity actividad = (MainActivity) requireActivity();
        // Los controles de las dos pantallas comparten el mismo monitor.
        vista.findViewById(R.id.boton_monitoreo_inicio).setOnClickListener(v -> actividad.cambiarMonitoreo());
        vista.findViewById(R.id.ir_sensor).setOnClickListener(v -> actividad.irAPestana(R.id.nav_sensor));
        vista.findViewById(R.id.ir_eventos).setOnClickListener(v -> actividad.abrirEventos(0));
        // El resumen solo muestra los totales. Los filtros se eligen en Eventos.
        vista.findViewById(R.id.info_sensor_inicio).setOnClickListener(v -> actividad.mostrarInformacionSensor());
        actualizar();
    }

    public void actualizar() {
        View vista = getView();
        if (vista == null) return;
        MainActivity actividad = (MainActivity) requireActivity();
        boolean activo = actividad.monitoreoActivo();
        boolean disponible = actividad.sensorDisponible();
        TextView estado = vista.findViewById(R.id.estado_inicio);
        TextView descripcion = vista.findViewById(R.id.descripcion_estado_inicio);
        Button boton = vista.findViewById(R.id.boton_monitoreo_inicio);
        estado.setText(!disponible ? R.string.sensor_no_disponible : activo ? R.string.estado_activo : R.string.estado_detenido);
        descripcion.setText(!disponible ? R.string.sensor_ausente_detalle : activo ? R.string.descripcion_activo : R.string.estado_descripcion);
        estado.setTextColor(ContextCompat.getColor(requireContext(), !disponible
                ? R.color.hero_rojo : activo ? R.color.hero_verde : R.color.blanco));
        // El estado del hardware es distinto del estado del monitoreo.
        TextView hardware = vista.findViewById(R.id.info_sensor_inicio_texto);
        hardware.setText(disponible ? R.string.sensor_disponible : R.string.sensor_no_disponible);
        hardware.setTextColor(ContextCompat.getColor(requireContext(), disponible ? R.color.alerta_verde : R.color.alerta_rojo));
        boton.setEnabled(disponible);
        boton.setText(activo ? R.string.detener : R.string.iniciar);
        ((TextView) vista.findViewById(R.id.total_inicio)).setText(getString(R.string.total_eventos, actividad.totalEventos()));
        // El resumen se calcula con el historial real, no con valores fijos.
        ((TextView) vista.findViewById(R.id.total_fuertes_inicio)).setText(
                String.valueOf(actividad.totalPorTipo(Evento.Tipo.FUERTE)));
        ((TextView) vista.findViewById(R.id.total_caidas_inicio)).setText(
                String.valueOf(actividad.totalPorTipo(Evento.Tipo.POSIBLE_CAIDA)));
    }
}
