# Mapa de empleados · Tareas 3.2 y 3.3

Aplicación Android de Programación Móvil I de la Universidad Tecnológica de Honduras (UTH). El directorio permite registrar y administrar empleados con Firebase y consultar sus ubicaciones de trabajo en Google Maps.

- **Paquete Android** `com.example.tarea31_firebase`
- **Proyecto Firebase y Google Cloud** `tarea-3-2-firebase-seguro-pm1`
- **Tecnologías** Kotlin, Jetpack Compose, Firebase Authentication, Realtime Database, Cloud Messaging, Crashlytics, Maps Compose y Google Play Services Location.
- **Modalidad** Trabajo individual. Ambas tareas tienen un valor de 3 puntos y fecha de entrega del 5 de diciembre de 2026.

## Tarea 3.2 · Firebase seguro

### Autenticación y CRUD

- Firebase Authentication permite crear una cuenta con correo y contraseña, iniciar sesión y cerrar sesión. El directorio requiere una sesión activa.
- Cada empleado nuevo guarda el UID del creador en `/empleados/{id}/uid`. Las fichas se pueden consultar con sesión y solo su dueño puede editarlas o eliminarlas.
- La app registra el UID en Crashlytics para asociar reportes a la sesión y lo limpia al salir.

### Reglas de Realtime Database

El archivo [database.rules.json](database.rules.json) bloquea el acceso general en la raíz. En `/empleados`, la lectura requiere autenticación. La creación requiere que el UID enviado coincida con `auth.uid`. Para modificar o eliminar, debe coincidir con el UID del registro existente. La edición conserva al propietario.

La regla `.validate` exige `uid`, `nombre`, `correo` y `salario`. El nombre debe contener texto y tener hasta 60 caracteres. El correo debe cumplir el formato definido y el salario debe ser numérico y mayor que cero.

En **Realtime Database → Reglas → Zona de pruebas de reglas** se pueden simular un caso permitido y otro denegado para autenticación, propiedad y cada validación. Para una prueba de escritura en un registro existente, usa el UID almacenado en el empleado. Para el caso denegado de propiedad, usa otra cuenta con el mismo valor y ruta.

### Cloud Messaging

Al iniciar sesión, la app obtiene el token de FCM y lo guarda en `/usuarios/{uid}/fcmToken`. `EmployeeMessagingService` actualiza el token cuando se renueva y muestra la notificación recibida en primer plano. En Android 13 o superior, la app solicita `POST_NOTIFICATIONS`. Para verificar la entrega, usa **Enviar mensaje de prueba** en Firebase Messaging y el token del dispositivo.

### Crashlytics

El módulo incluye el plugin y el SDK de Crashlytics. En la variante `debug`, **Probar Crashlytics** permite registrar un log junto con un error no fatal mediante `recordException()` y provocar un fallo fatal de prueba. Después del fallo, vuelve a abrir la app con conexión y revisa el reporte en Firebase. El código de prueba usa mensajes fijos y registra el UID de la sesión.

| Criterio | Puntos |
|---|---:|
| Registro, inicio y cierre de sesión | 0.50 |
| Reglas de sesión, propietario y validación, probadas en el Playground | 1.00 |
| Notificación FCM recibida | 0.75 |
| Crashlytics con log, error no fatal y fallo de prueba | 0.50 |
| Repositorio y video | 0.25 |
| **Total** | **3.00** |

**Evidencias de entrega.** Enlace al repositorio con las reglas, capturas del Playground con casos permitidos y denegados, notificación recibida y reporte de Crashlytics. El video de hasta cuatro minutos debe mostrar inicio de sesión, modificación ajena denegada, notificación y fallo registrado.

- [Capturas de Firebase seguro](Evidencias)
- [Informe de la Tarea 3.2](output/pdf/Informe_Tarea_3.2_Firebase_Seguro.pdf)
- [Video de la Tarea 3.2](Video/Video%20Demostrativo.mov)

## Tarea 3.3 · Google Maps y ubicación

### Maps SDK y seguridad de la clave

Maps Compose integra **Maps SDK for Android**. El plugin `secrets-gradle-plugin` lee `MAPS_API_KEY` desde `local.properties` y la inserta en el marcador del manifiesto durante la compilación. El archivo local está excluido de Git. En Google Cloud, limita la clave a **Maps SDK for Android**, al paquete de la app y a la SHA-1 del certificado con el que compilas.

### Permisos y ubicación

- La ficha y el mapa explican el uso de la ubicación y solicitan `ACCESS_FINE_LOCATION` y `ACCESS_COARSE_LOCATION` al pulsar el control correspondiente.
- `FusedLocationProviderClient.getCurrentLocation()` obtiene la ubicación mediante una consulta puntual con límite de tiempo y cancelación al salir de la pantalla.
- Con ubicación aproximada, la app informa que el resultado es aproximado. Si se deniega el permiso o se desactiva la ubicación del dispositivo, la app muestra un aviso y permite seguir usando la ficha y el mapa.

### Registro y mapa

- **Usar ubicación actual** guarda la posición en el borrador de la ficha. Al crear o editar, la app envía `latitud` y `longitud` juntas como números a Realtime Database. Las fichas sin coordenadas siguen siendo válidas.
- Las reglas validan latitud entre **−90 y 90** y longitud entre **−180 y 180**, con límites incluidos.
- El mapa general muestra un marcador por empleado con coordenadas válidas. Su ventana incluye el nombre y el puesto. Tócala para abrir la ficha.
- **Ver ubicación en el mapa** abre el marcador de la ficha. **Calcular Distancia** centra la cámara en la ubicación actual y muestra la distancia en línea recta al empleado seleccionado en metros o kilómetros.

| Criterio | Puntos |
|---|---:|
| Clave de Maps restringida y fuera de GitHub | 0.50 |
| Permisos y ubicación con manejo de errores | 0.75 |
| Empleados con coordenadas y reglas validadas | 0.50 |
| Mapa con marcadores y apertura de la ficha | 1.00 |
| Repositorio y video | 0.25 |
| **Total** | **3.00** |

**Evidencias de entrega.** Enlace al repositorio sin la clave, captura de la restricción de la clave en Google Cloud, captura de Realtime Database con latitud y longitud y video de hasta cuatro minutos. El video debe mostrar el registro con ubicación, los marcadores, la apertura de la ficha y el permiso denegado.

- [Capturas de Maps y ubicación](Evidencias%20Tarea%203.3)
- [Simulaciones de reglas de coordenadas](Evidencias/Evidencia%20Tarea3.3)
- [Informe de la Tarea 3.3](output/pdf/Informe_Tarea_3.3_Mapa_de_Empleados.pdf)
- [Video de demostración de la Tarea 3.3](Video%20Tarea%203.3/Video%20Demostrativo%20Tarea%203.3.mov) · versión de trabajo de 5:15, pendiente de recortar para la entrega.

## Configuración local

1. Abre el repositorio en Android Studio con el SDK Android requerido por Gradle. Para el emulador, usa una imagen con Google APIs o Google Play.
2. En Firebase, configura la aplicación Android, habilita el proveedor **Correo electrónico/contraseña** y prepara Realtime Database con [database.rules.json](database.rules.json). Si usas otro proyecto, añade su `google-services.json` a `app/` y verifica que `project_info.firebase_url` indique la instancia de Realtime Database.
3. En Google Cloud, habilita **Maps SDK for Android**. Obtén la SHA-1 de la variante con la que ejecutarás la app:

   ```bash
   bash gradlew :app:signingReport
   ```

4. Restringe tu clave a **Aplicaciones Android** con el paquete y la SHA-1, y limita sus API a **Maps SDK for Android**. En el archivo `local.properties` de la raíz, conserva `sdk.dir` y agrega:

   ```properties
   MAPS_API_KEY=TU_CLAVE_RESTRINGIDA
   ```

5. Comprueba que Git ignore el archivo y que no esté rastreado:

   ```bash
   git check-ignore -v local.properties
   git ls-files -- local.properties
   ```

   El primer comando muestra la regla de exclusión. El segundo debe quedar vacío.

6. Compila y ejecuta la variante `debug`:

   ```bash
   bash gradlew :app:assembleDebug
   ```

   En el emulador, inicia sesión, guarda un empleado con ubicación, abre el mapa y toca su marcador. La ventana de información abre la ficha. Para probar una distancia distinta de cero, usa una posición del emulador distinta de la posición guardada.
