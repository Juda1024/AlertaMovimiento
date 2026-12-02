
# AlertaMovimiento

Aplicación móvil nativa para Android que permite detectar movimientos
bruscos y posibles caídas del dispositivo mediante el acelerómetro.

Desarrollada como parte de la actividad académica de acceso a hardware
en aplicaciones móviles.

## Funcionalidades

- Verificación de la disponibilidad del acelerómetro.
- Inicio y detención del monitoreo.
- Lectura en tiempo real de los ejes X, Y y Z.
- Cálculo de la intensidad del movimiento.
- Clasificación de movimientos mediante umbrales.
- Prevención de eventos duplicados.
- Registro de eventos con fecha, hora y valores del sensor.
- Almacenamiento local mediante SharedPreferences.
- Historial con filtros y detalles de cada evento.
- Limpieza del historial con confirmación.
- Consulta de información del acelerómetro.

## Tecnologías utilizadas

- Java
- XML
- Android Studio
- Android SDK
- Material Design
- SensorManager
- SharedPreferences

## Pantallas

| Pantalla | Descripción |
|---|---|
| Inicio | Control del monitoreo y resumen de actividad. |
| Sensor | Lecturas del acelerómetro e intensidad en tiempo real. |
| Eventos | Historial, filtros, detalles y limpieza de registros. |

## Reglas de detección

La intensidad se estima mediante la magnitud de los tres ejes,
considerando la aceleración de la gravedad.

I = abs(sqrt(X² + Y² + Z²) - 9.81)

| Intensidad | Clasificación |
|---|---|
| Menor a 4 m/s² | Movimiento normal |
| Desde 4 hasta menos de 9 m/s² | Movimiento fuerte |
| Igual o superior a 9 m/s² | Posible caída |

El detector requiere un periodo de estabilización de 600 ms
antes de permitir el registro de un nuevo movimiento.

## Organización del proyecto

    com.example.alertamovimiento/
    ├── data/
    │   └── EventoStorage.java
    ├── model/
    │   └── Evento.java
    ├── sensor/
    │   ├── MovimientoDetector.java
    │   └── SensorMonitor.java
    ├── ui/
    │   ├── InicioFragment.java
    │   ├── SensorFragment.java
    │   └── EventosFragment.java
    └── MainActivity.java

El proyecto utiliza una estructura modular organizada por
responsabilidades para facilitar la comprensión y el mantenimiento
del código.

## Instalación y ejecución

1. Clonar o descargar el repositorio.
2. Abrir el proyecto en Android Studio.
3. Sincronizar las dependencias de Gradle.
4. Conectar un dispositivo Android o utilizar un emulador.
5. Ejecutar la aplicación.

Se recomienda utilizar un dispositivo físico para comprobar
el funcionamiento real del acelerómetro.

## Consideraciones

- La aplicación no requiere conexión a internet.
- El monitoreo funciona en primer plano.
- Los eventos se almacenan de forma local.
- La clasificación de posibles caídas se basa en umbrales
  experimentales con fines académicos.

## Versión

V1.2 - Versión final.

## Estado del proyecto

Desarrollo finalizado y funcionamiento comprobado en un
dispositivo Android físico.
