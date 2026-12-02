package com.example.alertamovimiento.ui;

import com.example.alertamovimiento.MainActivity;
import com.example.alertamovimiento.R;
import com.example.alertamovimiento.sensor.MovimientoDetector;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.ProgressBar;
import android.content.res.ColorStateList;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

public class SensorFragment extends Fragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup contenedor,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_sensor, contenedor, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(vista, savedInstanceState);
        vista.findViewById(R.id.boton_monitoreo_sensor).setOnClickListener(v ->
                ((MainActivity) requireActivity()).cambiarMonitoreo());
        vista.findViewById(R.id.acceso_historial_sensor).setOnClickListener(v ->
                ((MainActivity) requireActivity()).abrirEventos(0));
        vista.findViewById(R.id.info_sensor_detalle).setOnClickListener(v ->
                ((MainActivity) requireActivity()).mostrarInformacionSensor());
        actualizar();
    }

    public void actualizar() {
        View vista = getView();
        if (vista == null) return;
        MainActivity actividad = (MainActivity) requireActivity();
        boolean activo = actividad.monitoreoActivo();
        boolean disponible = actividad.sensorDisponible();
        Button boton = vista.findViewById(R.id.boton_monitoreo_sensor);
        boton.setText(activo ? R.string.detener : R.string.iniciar);
        boton.setEnabled(disponible);
        TextView estadoSensor = vista.findViewById(R.id.estado_sensor);
        estadoSensor.setTextColor(ContextCompat.getColor(requireContext(), !disponible
                ? R.color.alerta_rojo : activo ? R.color.alerta_verde : R.color.texto));
        estadoSensor.setText(!disponible
                ? R.string.sensor_no_disponible : activo ? R.string.estado_activo : R.string.estado_detenido);
        // Confirmamos si el sensor existe, aunque el monitoreo esté detenido.
        TextView hardware = vista.findViewById(R.id.info_sensor_detalle_texto);
        hardware.setText(disponible ? R.string.sensor_disponible : R.string.sensor_no_disponible);
        hardware.setTextColor(ContextCompat.getColor(requireContext(), disponible ? R.color.alerta_verde : R.color.alerta_rojo));
        actualizarLecturas();
        actualizarTotal();
    }

    public void actualizarLecturas() {
        View vista = getView();
        if (vista == null) return;
        MainActivity actividad = (MainActivity) requireActivity();
        TextView clasificacion = vista.findViewById(R.id.clasificacion);
        ProgressBar barra = vista.findViewById(R.id.barra_intensidad);
        if (!actividad.hayLectura()) {
            ponerValor(vista, R.id.valor_x, R.string.valor_vacio);
            ponerValor(vista, R.id.valor_y, R.string.valor_vacio);
            ponerValor(vista, R.id.valor_z, R.string.valor_vacio);
            ponerValor(vista, R.id.valor_intensidad, R.string.valor_vacio);
            clasificacion.setText(R.string.sin_lectura);
            clasificacion.setTextColor(ContextCompat.getColor(requireContext(), R.color.texto_secundario));
            barra.setProgressTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.primario)));
            barra.setProgress(0);
            return;
        }
        // Formateamos las lecturas con dos decimales, sin modificar los datos originales.
        ponerNumero(vista, R.id.valor_x, actividad.getX());
        ponerNumero(vista, R.id.valor_y, actividad.getY());
        ponerNumero(vista, R.id.valor_z, actividad.getZ());
        double intensidad = actividad.getIntensidad();
        ponerNumero(vista, R.id.valor_intensidad, intensidad);
        MovimientoDetector.Estado estado = MovimientoDetector.clasificar(intensidad);
        int texto, color;
        if (estado == MovimientoDetector.Estado.POSIBLE_CAIDA) {
            texto = R.string.posible_caida; color = R.color.alerta_rojo;
        } else if (estado == MovimientoDetector.Estado.FUERTE) {
            texto = R.string.movimiento_fuerte; color = R.color.alerta_ambar;
        } else {
            texto = R.string.movimiento_normal; color = R.color.alerta_verde;
        }
        clasificacion.setText(texto);
        int colorEstado = ContextCompat.getColor(requireContext(), color);
        clasificacion.setTextColor(colorEstado);
        barra.setProgressTintList(ColorStateList.valueOf(colorEstado));
        // La escala visual llega a 20 m/s². La lectura numérica no se limita.
        barra.setProgress((int) Math.min(200, Math.round(intensidad * 10)));
    }

    private void ponerValor(View vista, int id, int texto) {
        ((TextView) vista.findViewById(id)).setText(texto);
    }

    private void ponerNumero(View vista, int id, double numero) {
        ((TextView) vista.findViewById(id)).setText(getString(R.string.valor_sensor, numero));
    }

    public void actualizarTotal() {
        View vista = getView();
        if (vista == null) return;
        int total = ((MainActivity) requireActivity()).totalEventos();
        ((TextView) vista.findViewById(R.id.total_sensor)).setText(getString(R.string.ver_total_eventos, total));
    }
}
