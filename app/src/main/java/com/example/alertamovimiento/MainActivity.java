package com.example.alertamovimiento;

import com.example.alertamovimiento.data.EventoStorage;
import com.example.alertamovimiento.model.Evento;
import com.example.alertamovimiento.sensor.MovimientoDetector;
import com.example.alertamovimiento.sensor.SensorMonitor;
import com.example.alertamovimiento.ui.InicioFragment;
import com.example.alertamovimiento.ui.SensorFragment;
import com.example.alertamovimiento.ui.EventosFragment;

import android.os.Bundle;
import android.hardware.Sensor;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private BottomNavigationView barraNavegacion;
    private SensorMonitor monitor;
    private MovimientoDetector detector;

    // Cargamos el historial local al abrir y lo actualizamos cuando cambia un evento.
    private EventoStorage almacenamiento;
    private final List<Evento> eventos = new ArrayList<>();
    private float x, y, z;
    private double intensidad;
    private boolean hayLectura;
    private long ultimaActualizacionVisual;
    // 0: todos, 1: fuertes, 2: posibles caídas. Se elige desde Eventos.
    private int filtroEventos;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) filtroEventos = savedInstanceState.getInt("filtroEventos", 0);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Dejamos espacio para las barras del sistema.
        View principal = findViewById(R.id.principal);
        ViewCompat.setOnApplyWindowInsetsListener(principal, (vista, ventanas) -> {
            Insets bordes = ventanas.getInsets(WindowInsetsCompat.Type.systemBars());
            vista.setPadding(bordes.left, bordes.top, bordes.right, bordes.bottom);
            return ventanas;
        });

        almacenamiento = new EventoStorage(this);
        eventos.addAll(almacenamiento.recuperar());
        if (almacenamiento.huboErrorLectura()) {
            Toast.makeText(this, R.string.error_recuperar, Toast.LENGTH_LONG).show();
        }

        // El fondo es claro, por eso usamos iconos oscuros en las barras del sistema.
        WindowInsetsControllerCompat controlador = WindowCompat.getInsetsController(getWindow(), principal);
        controlador.setAppearanceLightStatusBars(true);
        controlador.setAppearanceLightNavigationBars(true);

        detector = new MovimientoDetector(new MovimientoDetector.Listener() {
            @Override
            public void nuevoEvento(Evento evento) {
                eventos.add(0, evento); // El más reciente se muestra primero.
                guardarHistorial();
                actualizarHistorial();
            }

            @Override
            public void actualizarEvento(Evento evento) {
                // Sigue siendo el mismo movimiento, solo cambiaron sus valores máximos.
                if (!eventos.isEmpty()) {
                    eventos.set(0, evento);
                    guardarHistorial();
                    actualizarHistorial();
                }
            }
        });
        monitor = new SensorMonitor(this, this::recibirLectura);

        barraNavegacion = findViewById(R.id.barra_navegacion);
        barraNavegacion.setOnItemSelectedListener(item -> {
            int opcion = item.getItemId();
            if (opcion == R.id.nav_inicio || opcion == R.id.nav_sensor || opcion == R.id.nav_eventos) {
                mostrarPantalla(opcion);
                return true;
            }
            return false;
        });
        if (savedInstanceState == null) mostrarPantalla(R.id.nav_inicio);
    }

    private void mostrarPantalla(int opcion) {
        Fragment pantalla;
        if (opcion == R.id.nav_sensor) pantalla = new SensorFragment();
        else if (opcion == R.id.nav_eventos) pantalla = new EventosFragment();
        else pantalla = new InicioFragment();
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.contenedor_pantallas, pantalla).commit();
    }

    public void irAPestana(int opcion) {
        barraNavegacion.setSelectedItemId(opcion);
    }

    // Los accesos al historial muestran todos los eventos por defecto.
    public void abrirEventos(int filtro) {
        cambiarFiltroEventos(filtro);
        irAPestana(R.id.nav_eventos);
    }

    public void cambiarFiltroEventos(int filtro) {
        filtroEventos = filtro >= 0 && filtro <= 2 ? filtro : 0;
    }

    public int getFiltroEventos() { return filtroEventos; }

    @Override
    protected void onSaveInstanceState(Bundle estado) {
        estado.putInt("filtroEventos", filtroEventos);
        super.onSaveInstanceState(estado);
    }

    // Mostramos lo que Android reconoce del acelerómetro, sin encenderlo.
    public void mostrarInformacionSensor() {
        Sensor sensor = monitor.obtenerSensor();
        String titulo = getString(sensor == null ? R.string.sensor_no_disponible : R.string.sensor_disponible);
        String detalle = sensor == null ? getString(R.string.sensor_ausente_detalle)
                : getString(R.string.sensor_info_detalle, sensor.getName(), sensor.getVendor(),
                sensor.getMaximumRange(), sensor.getResolution());
        new AlertDialog.Builder(this).setTitle(titulo).setMessage(detalle)
                .setPositiveButton(R.string.cerrar, (dialogo, cual) -> dialogo.dismiss()).show();
    }

    public void cambiarMonitoreo() {
        if (monitor.estaActivo()) {
            detenerMonitoreo();
        } else {
            // Solo llegamos a iniciar cuando el usuario toca el botón.
            detector.reiniciar();
            hayLectura = false;
            ultimaActualizacionVisual = 0;
            if (!monitor.iniciar()) {
                Toast.makeText(this, R.string.error_sensor, Toast.LENGTH_SHORT).show();
            }
            actualizarPantalla();
        }
    }

    private void recibirLectura(float x, float y, float z, long tiempoSensor) {
        this.x = x;
        this.y = y;
        this.z = z;
        intensidad = MovimientoDetector.calcularIntensidad(x, y, z);
        hayLectura = true;
        detector.procesar(x, y, z, tiempoSensor, System.currentTimeMillis());
        // Procesamos todas las lecturas, pero limitamos el refresco visual a 10 veces por segundo.
        if (ultimaActualizacionVisual != 0 && tiempoSensor - ultimaActualizacionVisual < 100_000_000L) return;
        ultimaActualizacionVisual = tiempoSensor;
        // Solo actualizamos las lecturas si la pantalla Sensor está visible.
        Fragment pantalla = getSupportFragmentManager().findFragmentById(R.id.contenedor_pantallas);
        if (pantalla instanceof SensorFragment) ((SensorFragment) pantalla).actualizarLecturas();
    }

    private void detenerMonitoreo() {
        monitor.detener();
        detector.reiniciar();
        hayLectura = false;
        actualizarPantalla();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Al salir de la app dejamos de usar el sensor para ahorrar batería.
        // Al regresar, el usuario puede volver a pulsar Iniciar.
        if (monitor != null && monitor.estaActivo()) detenerMonitoreo();
    }

    private void actualizarPantalla() {
        Fragment pantalla = getSupportFragmentManager().findFragmentById(R.id.contenedor_pantallas);
        if (pantalla instanceof InicioFragment) ((InicioFragment) pantalla).actualizar();
        if (pantalla instanceof SensorFragment) ((SensorFragment) pantalla).actualizar();
        // Si salimos de la app desde Eventos, el monitoreo se detiene y cambia el botón de limpiar.
        if (pantalla instanceof EventosFragment) ((EventosFragment) pantalla).actualizarBotonLimpiar();
    }

    public boolean limpiarHistorial() {
        // Volvemos a comprobar el estado antes de borrar, aunque el botón ya esté deshabilitado.
        if (monitoreoActivo() || eventos.isEmpty()) return false;
        if (!almacenamiento.limpiar()) {
            // Si no se pudo escribir el borrado, conservamos los eventos e intentamos restaurar la clave.
            almacenamiento.guardar(eventos);
            Toast.makeText(this, R.string.error_limpiar, Toast.LENGTH_LONG).show();
            return false;
        }
        // Limpiamos también la lista en memoria para que los contadores vuelvan a cero.
        eventos.clear();
        filtroEventos = 0;
        actualizarHistorial();
        Toast.makeText(this, R.string.historial_limpiado, Toast.LENGTH_SHORT).show();
        return true;
    }

    private void guardarHistorial() {
        // Guardamos tanto un evento nuevo como el aumento de intensidad del anterior.
        if (!almacenamiento.guardar(eventos)) {
            Toast.makeText(this, R.string.error_guardar, Toast.LENGTH_SHORT).show();
        }
    }

    private void actualizarHistorial() {
        Fragment pantalla = getSupportFragmentManager().findFragmentById(R.id.contenedor_pantallas);
        if (pantalla instanceof EventosFragment) ((EventosFragment) pantalla).actualizar();
        if (pantalla instanceof InicioFragment) ((InicioFragment) pantalla).actualizar();
        if (pantalla instanceof SensorFragment) ((SensorFragment) pantalla).actualizarTotal();
    }

    public boolean sensorDisponible() { return monitor != null && monitor.disponible(); }
    public boolean monitoreoActivo() { return monitor != null && monitor.estaActivo(); }
    public boolean hayLectura() { return hayLectura; }
    public float getX() { return x; }
    public float getY() { return y; }
    public float getZ() { return z; }
    public double getIntensidad() { return intensidad; }
    public int totalEventos() { return eventos.size(); }
    public int totalPorTipo(Evento.Tipo tipo) {
        int total = 0;
        for (Evento evento : eventos) {
            if (evento.tipo == tipo) total++;
        }
        return total;
    }
    public List<Evento> obtenerEventos() { return new ArrayList<>(eventos); }
}
