# Decisiones — App Android del operador

Registro de decisiones y supuestos. Fuentes de verdad, en este orden: `APP-OPERADOR-API.md` →
`APP-OPERADOR-NATIVA.md` → "Decisiones tomadas" del prompt. Lo que no cubren queda aquí.

## Respuestas de la fase 0

| # | Tema | Decisión |
|---|---|---|
| 1 | Funciones sin endpoint (QR, Firestore, pasajeros +/–, Registros, Directorio, Tickets, Crear contraseña, OTP, versión) | **Se quedan como están**; se conectarán en versiones futuras. Siguen usando su Retrofit propio (`@Named("legacy")`, `apiUrl` de local.properties) y sus mocks. |
| 2 | Rango del DatePicker | 7 días atrás a 7 días adelante (fase 2). |
| 3 | Llamar a monitoreo | Todavía no hay número: el botón no se implementa por ahora. |
| 4 | Versiones de Compose | Las más recientes compatibles con el toolchain actual (ver abajo). |
| 5 | Estructura de paquetes | Código nuevo en `core/*` y `feature/*`; las pantallas que se complementan se mueven a su feature cuando se tocan (login en fase 1). Lo heredado se queda en `data/ domain/ presentation/`. |
| 6 | Identidad de la app | Sin cambios: `jsapps.qr.lector`, "BusQRLector", título "QRide". |
| — | minSdk | 26 (Android 8.0). Lint no reporta `NewApi`. El color dinámico solo se usa en Android 12+. |
| — | Socket.IO / FCM | Socket.IO en fase 5 dentro del servicio; FCM fuera de v1 (no se manda `push_token`). |
| — | URL de producción | Placeholder `https://servidor.invalid/` hasta la fase 7. |

## Versiones

- **Compose BOM 2026.06.01** (Compose 1.11.4, Material 3 **1.4.0 estable**), Navigation 3 **1.2.1**, lifecycle **2.10.0**
  (incluye `lifecycle-viewmodel-navigation3`), DataStore 1.3.0, kotlinx-serialization 1.9.0.
- Compose 1.12 (BOM 2026.08.00+) y lifecycle 2.11 exigen **AGP 9.1 y compileSdk 37**; el proyecto usa AGP 8.13.2 y
  compileSdk 36, y Android Studio 2025.2 no soporta AGP 9.1. Se queda en la última versión compatible hasta decidir esa
  migración.
- Se quitó Material 3 `1.5.0-alpha15`; el escáner QR usaba `CircularWavyProgressIndicator` (solo existe en la alfa) y
  ahora usa `CircularProgressIndicator`.
- Se quitaron dependencias sin uso: `adaptive-navigation3` (alfa), `play-services-maps` (el mapa es MapLibre), el plugin
  kapt y los alias duplicados de `navigation3`.
- Fase 5: `io.socket:socket.io-client` **2.1.2** (la última; la API pide Socket.IO v4 = cliente Java 2.x).

## Configuración (local.properties)

| Clave | Uso | Si falta |
|---|---|---|
| `BASE_URL_DEV` | URL base del flavor `dev`, **sin `/app`** | `http://10.0.2.2:8020/` (emulador) |
| `BASE_URL_PROD` | URL base del flavor `prod` | `https://servidor.invalid/` |
| `MAP_STYLE_URL` | Estilo de MapLibre | OpenFreeMap `liberty` |
| `apiUrl`, `storeUrl`, `appVersion` | Solo funciones heredadas | valores previos |

- `MAPS_API_KEY` no se usa: MapLibre + OpenFreeMap no necesitan llave. Se cambió por `MAP_STYLE_URL`.
- En `dev`, la URL que se escriba en el diálogo del login (ícono de servidor) tiene prioridad sobre la de BuildConfig.
  Solo se puede cambiar sin sesión, porque el token pertenece al servidor donde se obtuvo.
- No se usa `applicationIdSuffix` en dev: `google-services.json` solo tiene el cliente `jsapps.qr.lector`.

## Red y errores

- El servidor no envuelve respuestas. Todo pasa por `ApiCaller` → `AppResult<T>` / `DataError`; ningún DTO, Retrofit u
  OkHttp sale de la capa de datos.
- `DataError.Server` conserva `httpStatus`, `code` (enum de los códigos documentados), `rawCode` y el `message` del
  servidor. La UI **siempre** muestra el `message` cuando existe; solo usa textos propios para sin red, timeout,
  respuesta inválida o 5xx sin mensaje.
- `Json { explicitNulls = false }`: los campos null se **omiten**. El servidor acepta campos ausentes, pero responde 400 si
  recibe `null` en latido, eventos (`fecha`/`lat`/`lng`), incidencias y `finalizar.km` (sus esquemas zod son `.optional()`
  sin `.nullable()`).
- **401 global**: `SIN_TOKEN`, `TOKEN_INVALIDO` y `SESION_CERRADA` en cualquier llamada cierran la sesión y la app vuelve al
  login mostrando el `message`. Solo cierra la sesión si el token de esa petición es el token actual (una respuesta vieja
  no tumba un login nuevo). El login (`CREDENCIALES_INVALIDAS`) y el logout no disparan este cierre.
- `SessionManager.end()` corre en `NonCancellable`: la limpieza no se corta cuando la pantalla que la pidió se destruye.
  Cada fase registra su limpieza con un `SessionEndListener` (`@IntoSet`).
- Logs de OkHttp solo en debug y en nivel `BASIC`, con `Authorization` redactado. Nunca `BODY`: el login lleva el PIN y la
  respuesta el token.
- Timeouts: conexión 15 s, lectura/escritura 30 s, total 60 s (lotes de 500 puntos en redes lentas).
- Cleartext: `prod` solo HTTPS; `dev` permite HTTP (network security config por flavor).

## Sesión y almacenamiento

- Token, operador, `dispositivo_id`, `config` y `device_id` en **DataStore cifrado con AES-256-GCM** y llave en
  AndroidKeyStore (`KeystoreCipher`). No se usa EncryptedSharedPreferences (deprecado). El PIN no se guarda.
- Si la llave del Keystore se pierde o el archivo se daña, el almacén se reinicia (hay que volver a iniciar sesión y se
  genera otro `device_id`).
- `device_id`: UUID v4 generado una vez por instalación; sobrevive al logout.
- `allowBackup=false` y reglas de respaldo que excluyen todo: la llave no viaja con el respaldo, el `device_id` es por
  instalación y las colas sin enviar no deben aparecer en otro celular.
- Si el servidor omite algún campo de `config`, se usan los valores documentados (500, 50, 10, 60, 15, 60).
- La tabla heredada `userData` (Room) se eliminó en la fase 2: guardaba la sesión de prueba con el jwt en claro y nada más la usaba.

## Login

- Número de empleado: se guarda en mayúsculas, sin espacios, máx. 20. PIN: solo dígitos, 4–100 (límites del esquema del
  servidor).
- `EMPRESA_REQUERIDA`: se muestra el `message` del servidor y aparece el campo "Número de empresa"; el reintento manda
  `empresa_id`. Si cambia el número de empleado, el campo desaparece.
- Navegación: la raíz sigue al estado de sesión (login → app, logout/401 → login). "Crear contraseña" (heredado) ya no
  entra a la app sin sesión: regresa al login.
- Se agregó `rememberViewModelStoreNavEntryDecorator()`: antes todos los ViewModels vivían lo mismo que la Activity.

## Zona horaria

- El servidor convierte las fechas con la zona de la sesión de PostgreSQL (`current_setting('TimeZone')`) y calcula "hoy"
  con `TZ_EMPRESA` (por defecto `America/Mexico_City`); no usa `empresas.zona_horaria`. Hoy la base y las dos empresas
  demo están en `America/Mexico_City`.
- **Supuesto**: producción corre con la misma zona. La app usa la constante `ServerTime.ZONE`.

## Hallazgos del servidor no documentados

- `POST /app/login` puede responder **402 `SUSCRIPCION_SUSPENDIDA`** y **409 `LIMITE_PLAN`** (`AppOperadorController.login`).
  No están en APP-OPERADOR-API.md. La app no los tipa (quedan como `ApiErrorCode.UNKNOWN` con `rawCode`) y muestra su
  `message`. Conviene agregarlos al contrato.
- El `message` de `EMPRESA_REQUERIDA` ("…; manda empresa_id") está pensado para desarrolladores; se muestra tal cual por
  la regla de mostrar siempre el `message`. Sugerencia para el back: redactarlo para el operador.
- `GET /app/yo` no es nulo en `empresa`, pero el DTO lo acepta como opcional para no fallar si llegara null.

## Fase 2 — Viajes y catálogos

**Estructura**
- "Mis viajes" (`ServicesScreen`) y el detalle (`ServiceDetail`) se movieron a `feature/trips/presentation/{list,detail}`.
  El repositorio heredado `ServicesRepository` se dividió: lo de viajes lo reemplaza `TripRepository`; lo de pasajeros a
  bordo (QR, sin QR, descenso) queda como `PassengersRepository` con sus mocks, sin cambios de comportamiento.
- Se borró el modelo de prueba `Service`/`Stop`, sus casos de uso y la máquina de 5 pasos del botón (era sobre datos
  falsos). El botón principal regresa en la fase 3 con la tabla §4.3.

**Caché (Room v3)**
- Tablas `trips`, `stops`, `day_trips` (qué viajes trajo cada fecha consultada y en qué orden), `day_fetches` (hora de la
  última descarga correcta de cada fecha, aunque viniera vacía) y `catalogs`. Esquema exportado en `app/schemas/`.
- `day_trips` existe aparte de `trips.date` porque la consulta de hoy incluye viajes de ayer que siguen activos. Un viaje
  se borra solo cuando ya no aparece en ninguna fecha consultada.
- Las paradas se guardan con llave `(trip_id, id)`: la parada es del trazo y varios viajes comparten trazo, pero la llegada
  es de cada viaje.
- Las fechas del servidor se guardan como llegan (sin zona) y se interpretan al leer.
- Se conservan las fechas de 8 días atrás a 8 adelante (el rango del DatePicker ±1 día de margen); lo demás se poda en
  cada descarga.
- No hay endpoint de un solo viaje: "actualizar" en el detalle vuelve a pedir `GET /app/viajes?fecha=<fecha del viaje>`.
  Si el viaje ya no viene, el detalle muestra "Este viaje ya no está disponible".
- De la versión 1–2 (tabla `userData`) se migra de forma destructiva; de la 3 en adelante, migraciones reales
  (las colas de las fases 3–4 no se pueden perder).

**Lista y detalle**
- "Hoy" es la fecha de la empresa (`America/Mexico_City`), no la del celular en UTC. Se recalcula al recargar por si la app
  quedó abierta pasada la medianoche.
- DatePicker con días fuera de rango deshabilitados; Hoy / Mañana como chips.
- Sin caché y sin red: pantalla de error con Reintentar. Con caché: se muestra lo guardado con "Sin conexión — datos de
  HH:MM" (o "No se pudo actualizar — datos de HH:MM" y el `message` del servidor si fue otro error).
- Chip de estatus con el `estatus_nombre` del servidor y color por `clave`; estatus desconocidos se muestran en gris y
  son de solo lectura.
- Card de resumen en viajes `terminado`: pasajeros, paradas registradas / total y km (`km_recorrido` → estimado por GPS
  [fase 4] → `kilometros` planeados, con su leyenda).
- La sección heredada de pasajeros a bordo (escanear QR, registro sin QR, descenso) se muestra solo con el viaje en
  `en_curso`: en `en_traslado` todavía no sube nadie.
- Mapa: MapLibre con `MAP_STYLE_URL`, trazo como línea y paradas numeradas (gris pendiente, verde registrada) con capas
  GeoJSON. Los números usan la fuente "Noto Sans Bold" de OpenFreeMap; con otro estilo que no la tenga solo se ven los
  círculos. La posición actual del celular se agrega en la fase 4 (necesita el permiso de ubicación).
- El indicador fijo del GPS (§4.9) llega en la fase 4.

**Catálogos**
- Se recargan en segundo plano después de cada login (`SessionStartListener`); sin red se queda la caché anterior. La
  recarga al abrir Incidencias llega en la fase 6.
- Al cerrar sesión (logout o 401) se borran viajes y catálogos: son del operador y de su empresa. Las colas de las fases
  siguientes solo se borran en logout; con 401 se pausan.

**Pruebas**
- No hay emulador y el celular conectado tiene la app instalada, así que las pruebas de Room y de los repositorios corren
  en la JVM con Robolectric (Room en memoria + MockWebServer con los JSON literales del contrato). Las instrumentadas
  (`TripDaoTest`, `KeystoreCipherTest`, `LogInContentTest`) compilan y quedan para correr en un emulador.

## Fase 3 — Acciones del viaje

**Botón principal (§4.3)**
- `MainActionResolver` es una función pura sobre el estado efectivo del viaje: programado → Confirmar; confirmado →
  Iniciar recorrido; en_traslado / en_curso con paradas pendientes → "Llegué a parada N" (la siguiente sin
  `hora_llegada` por `orden`); sin pendientes → Finalizar; terminado, cancelado u otro → sin botón.
- **Desconfirmado = sin botón en cualquier estatus**, como dice la tabla (el servidor solo bloquea Confirmar). Si
  monitoreo desconfirma un viaje ya iniciado, el operador no puede finalizarlo desde la app. "Llamar a monitoreo" sigue
  pendiente de número.
- Finalizar anticipado: con paradas pendientes hay un botón secundario "Finalizar" que pregunta "Aún hay paradas sin
  registrar, ¿finalizar?". La sugerencia de "parada a < 150 m" (opcional) no se implementó.
- Después de cada acción el botón queda deshabilitado 0.8 s: con el estado optimista cambia al instante a la siguiente
  acción y un doble toque en Confirmar iniciaría el recorrido.
- Finalizar: pasajeros 0–500 obligatorio (lo que valida el servidor; la especificación decía 0–60), km 0–5000 opcional,
  acepta coma o punto. El botón del diálogo es la confirmación. La sugerencia de km por GPS llega en la fase 4.

**Cola `pending_actions` (Room v4, AutoMigration 3→4)**
- Cada toque guarda una fila con el cuerpo exacto a enviar y la **hora del toque** (no la de leer el GPS ni la del envío),
  ISO 8601 con zona. `lat`/`lng` de la última ubicación de < 2 min o una lectura nueva con tope de 5 s; sin permiso
  (llega en la fase 4) se omiten.
- En lugar de guardar `url` y `metodo` (§6.2) se guarda el tipo de acción y la ruta se arma al enviar.
- Las filas guardan el `operator_id`: tras un 401 y el login de otro operador, lo pendiente del anterior no se envía con el
  token equivocado ni se mezcla en su pantalla; se envía cuando el dueño vuelve a entrar.
- Sin FK a `trips`: la caché se poda y se borra al cerrar sesión, la cola no.
- **Estado efectivo** = caché del servidor + acciones pendientes aplicadas en orden por `TripOverlay`, con las mismas
  precondiciones que el servidor. Así la UI cambia al instante sin red, el viaje muestra "Pendiente de enviar" y un refresh
  no borra lo hecho.
- Mientras el estatus venga del celular, el chip usa el texto propio del estatus (no hay `estatus_nombre` del servidor).

**Envío**
- FIFO por viaje: si la acción más vieja de un viaje falla, las siguientes de ese viaje esperan (el servidor rechazaría
  "iniciar" antes de "confirmar"); los demás viajes siguen. Sin red o timeout se corta la pasada completa.
- Resultado: 2xx (incluido `ya_registrado: true`) → se borra y se adelanta la caché en la misma transacción (sin
  regresar al estatus anterior mientras llega la recarga); 400/403/404/409 y otros 4xx → queda como **rechazada** con el
  `message` del servidor, no se reintenta, y el detalle la muestra hasta que el operador toca "Entendido"; 401 → pausa
  (la sesión se cierra y se reanuda al volver a entrar); 5xx, 408, 429, timeout, sin red → reintento.
- Tras la pasada se recargan los viajes tocados: el servidor manda (horas reales, `ya_registrado` con la hora original).
- Acciones con más de 7 días sin poder enviarse se marcan rechazadas ("Se descartó porque llevaba más de 7 días…").
- Cuándo se envía: al tocar (intento inmediato en el proceso), al volver la red (callback de conectividad), al iniciar
  sesión y con un trabajo único de WorkManager (requiere red) para reintentos aunque cierren la app.
- Backoff: 30 s, 1, 2, 4 y 5 min de tope. El backoff de WorkManager no tiene tope configurable (llega a 5 h), así que el
  worker se reprograma solo con el retraso calculado. Un mutex evita enviar la misma acción dos veces en paralelo.
- WorkManager se actualizó al catálogo de versiones sin cambiar la versión (2.9.0); se revisa en la fase 4 con el servicio
  en primer plano.

**Cerrar sesión**
- Si hay acciones sin enviar, el diálogo avisa "Hay N acciones sin enviar…" y antes de cerrar se intenta enviarlas
  (máx. 10 s). Logout borra la cola; un 401 no.

**Pruebas**
- Migración 3→4: Robolectric no encuentra los esquemas como assets, así que la prueba crea la base v3 con el SQL exacto de
  `3.json` (desde el classpath) y la abre con Room v4, que migra y valida el esquema.

## Fase 4 — Servicio de ubicación

**Restricciones de Android para el Foreground Service (targetSdk 36), revisadas en la documentación oficial**
- Desde Android 12 no se puede iniciar un Foreground Service con la app en segundo plano
  (`ForegroundServiceStartNotAllowedException`). BOOT_COMPLETED, LOCKED_BOOT_COMPLETED y MY_PACKAGE_REPLACED **sí** son
  excepciones; WorkManager / JobScheduler **no** lo son.
  (developer.android.com/develop/background-work/services/fgs/restrictions-bg-start)
- Android 15 prohíbe iniciar desde BOOT_COMPLETED los tipos dataSync, camera, mediaPlayback, phoneCall, mediaProjection y
  microphone. **`location` no está en la lista.** (about/versions/15/behavior-changes-15)
- Permisos "mientras se usa": un servicio tipo `location` creado desde segundo plano solo accede a la ubicación si la app
  tiene `ACCESS_BACKGROUND_LOCATION`. La página de tipos lo dice en general; la de restricciones lo limita a ciertos
  arranques (componentes del sistema, notificaciones…) y no menciona BOOT_COMPLETED. **Ambiguo: hay que probarlo en
  dispositivo.** (fgs/service-types#location y restrictions-bg-start#wiu-restrictions)
- Android 14+: el tipo `location` requiere `FOREGROUND_SERVICE_LOCATION` en el manifest y un permiso de ubicación concedido
  al llamar `startForeground`; si no, `SecurityException`. Por eso el servicio **nunca se inicia sin permiso** y
  `startForeground` va primero y protegido.
- Android 16: los trabajos de WorkManager que corren junto a un Foreground Service cuentan para la cuota de ejecución. El
  envío principal va dentro del servicio (cada `intervalo_envio_s`); WorkManager queda de respaldo.

**Cómo se usa**
- **Quién enciende y apaga el servicio:** `TrackingCoordinator` observa los viajes iniciados según el estado efectivo (caché +
  cola): "Iniciar recorrido" lo enciende y "Finalizar" del último viaje lo apaga, también sin red. Se apaga si monitoreo
  cancela o cierra el viaje (al recargar ya no está activo), en logout y con un 401 (la caché se borra). El propio servicio
  se detiene si se queda sin viajes iniciados.
- **Tras reiniciar o actualizar la app:** `BootReceiver` (BOOT_COMPLETED / MY_PACKAGE_REPLACED). Con sesión, viaje iniciado y
  permiso "todo el tiempo" inicia el servicio; sin ese permiso, o si el sistema lo rechaza, publica la notificación
  "Ubicación en pausa — toca para reanudar" (tocar una notificación sí permite iniciarlo). Además, cada vez que la app pasa
  a primer plano se reintenta.
- `START_STICKY`: si el sistema mata el servicio lo recrea; si al recrearlo no puede pasar a primer plano, se detiene y el
  indicador lo marca en rojo ("El envío de ubicación se detuvo — Reanudar").
- Notificación persistente en canal de baja importancia: "Compartiendo ubicación del viaje #N"; tocarla abre el detalle.

**Lectura del GPS**
- FusedLocationProviderClient con las frecuencias de `config`: movimiento (≥ 3 km/h) alta precisión cada
  `intervalo_movimiento_s` y 10 m; detenido (< 3 km/h por más de 2 min) balanceado cada `intervalo_detenido_s`. Vuelve a
  movimiento con un punto > 3 km/h o > 50 m del último ancla. Como con 10 m de distancia mínima el proveedor deja de mandar
  puntos al detenerse, también hay un reloj cada 30 s que evalúa el cambio a detenido.
- Filtro: precisión > `precision_maxima_m`, 0,0 y coordenadas fuera de rango se descartan. Velocidad (×3.6), rumbo, batería
  fuera del rango del servidor se mandan vacíos en lugar de arriesgar un 400 de todo el lote. Puntos sin precisión se
  aceptan (el servidor solo descarta los que traen > 50).
- **Se pide ubicación precisa**: con la aproximada (≈ 2 km) el servidor descartaría todos los puntos; el indicador lo marca
  en rojo.

**Cola y envío de puntos (Room v5, AutoMigration 4→5)**
- `location_points` con llave única (operador, hora del punto): no hay duplicados y, tras un 401, los puntos esperan a su
  operador. Tope de 50,000: se borran los más viejos.
- Lotes de hasta `lote_maximo`, los más viejos primero. 200 → se borran todos los enviados (incluidos los descartados);
  413 → se divide a la mitad hasta que pase; 400 (u otro 4xx) → se borra el lote y se registra en el log sin coordenadas;
  401 → pausa; 5xx, 408, 429, timeout o sin red → se conservan, con backoff.
- Orden al sincronizar: acciones, luego puntos (§9); el latido va después (fase 5).
- Además del envío del servicio, un trabajo periódico de 15 min con red como requisito (KEEP) por si el servicio murió con
  datos en cola; se cancela en logout.
- Los `comandos` de la respuesta se procesan desde la fase 5.

**Km por GPS**
- `trip_odometers` acumula Haversine entre puntos aceptados mientras cada viaje está iniciado (los puntos se borran al
  enviarse, el acumulado no). Se ignoran tramos que implicarían > 200 km/h (mismo umbral que el servidor para saltos).
- Se sugiere en Finalizar ("Medido por GPS: X km — Usar") y en el resumen del viaje terminado cuando el servidor no tiene
  `km_recorrido` (leyenda "estimado").

**Permisos (§6.3) y aviso destacado**
- Asistente tras el primer login y desde el indicador rojo: notificaciones → aviso destacado → ubicación precisa → "todo el
  tiempo" → exclusión de ahorro de batería con guía por fabricante (dontkillmyapp.com). Cada paso tiene su explicación y
  "Ahora no"; al final, un resumen con lo que falta y botones a Ajustes.
- El aviso destacado va **justo antes** de pedir ubicación y menciona el uso "incluso cuando la app está cerrada o no se
  está usando", como lo exige la política de Google Play. Si el operador lo declina, no se pide ubicación.
- "Iniciar recorrido" sin permiso de ubicación no se bloquea (la acción queda en la cola) pero abre el asistente; en cuanto
  se concede, el servicio arranca.
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`: Google Play revisa su uso; se justifica como rastreo de flota durante el viaje.
  Si Play lo rechaza, se quita el permiso y el paso abre la lista general de optimización.
- Los permisos se releen cada vez que la app pasa a primer plano y al cambiar el GPS desde el panel rápido.

**Indicador del GPS (§4.9)**
- En "Mis viajes" y en el detalle. Rojo con acción: falta ubicación precisa → asistente; GPS apagado → Ajustes de ubicación;
  falta "todo el tiempo" / notificaciones / ahorro de batería → asistente. Los rojos se muestran aunque no haya viaje, para
  corregirlos antes de salir. Se agregó un rojo que la tabla no tiene: viaje iniciado con el servicio detenido ("Reanudar").
- Amarillo: sin red o último envío fallido, con los puntos en cola. Gris: sin viaje iniciado. Verde: lo demás.

**Otros**
- El mapa del detalle muestra la posición actual: la última aceptada por el servicio o una lectura al abrir el detalle.
- Las acciones ya llevan `lat`/`lng` cuando hay permiso.
- Logout: "Hay N datos sin enviar" cuenta acciones y puntos; logout borra puntos y odómetros, un 401 no.
- MainActivity es `singleTop` para que la notificación abra el viaje en la misma instancia.
- WorkManager se queda en 2.9.0: el servicio de ubicación no depende de él.

## Fase 5 — Latido y comandos remotos

**Latido (`POST /app/latido`, §7)**
- Mientras corre el servicio: cada `intervalo_latido_s` (el primero al iniciarlo) y uno inmediato si cambian el GPS, el
  permiso de ubicación o el de "todo el tiempo". La batería sola no dispara latidos extra.
- Al volver la red: acciones → puntos → latido (§9). La respuesta del latido trae los comandos pendientes, así que hace
  las veces de "consultar comandos"; no se llama además `GET /app/comandos` (devolvería la misma lista).
- Fuera de turno: el trabajo periódico de 15 min manda un latido si no hubo otro dentro del intervalo (el opcional de §6.1).
  Lleva batería, GPS, permisos, red y versión; **nunca ubicación**.
- No se encola: si falla se descarta y el siguiente lo sustituye. Un 401 cierra la sesión como cualquier otra llamada.
- Campos: el esquema del servidor no acepta `null` en el latido; los desconocidos (batería, cargando) se omiten. `red` se
  corta a 20 caracteres y `version_app` a 30.
- **`red`**: `wifi`, `ethernet`, `vpn`, `sin_red`, o la generación móvil `2g` / `3g` / `4g` / `5g`. La generación sale de
  `NetworkInfo.getSubtype()` (obsoleto pero funcional) porque `TelephonyManager.getDataNetworkType()` exige
  READ_PHONE_STATE desde Android 11 y no vale otro permiso peligroso por un dato informativo. Si no se conoce, `celular`.
  5G NSA se reporta como LTE → `4g`. La web muestra el valor tal cual (columna SEÑAL).

**Reloj desfasado**
- `hora_servidor` se ancla al reloj monotónico del teléfono (`elapsedRealtime`) en el punto medio de la petición (resta la
  mitad de la latencia). Desfase = hora del teléfono − hora del servidor; con más de 2 min en cualquier sentido el indicador
  se pone rojo: "Revisa la fecha y hora del teléfono — Ajustar" (abre Ajustes de fecha y hora).
- Prioridad del rojo: después de "falta ubicación precisa" y "GPS apagado", antes de los demás permisos.
- Se recalcula al recibir `ACTION_TIME_CHANGED`: si el operador corrige la hora, el aviso desaparece sin esperar otro latido.
- Vive en memoria; tras reiniciar el proceso se vuelve a medir con el siguiente latido. No se corrigen las fechas de los
  puntos: solo se avisa (§7).

**Comandos (`ping`, §4 y §8)**
- Canales: respuesta del latido, respuesta de `POST /app/posiciones`, `GET /app/comandos` cada vez que la app pasa a primer
  plano con sesión, y el socket.
- Un solo procesador para todos: deduplica por `id`, ignora tipos desconocidos sin contestarlos, pide ubicación fresca
  (`getCurrentLocation`, 10 s; si falla, la última conocida; si no hay, sin lat/lng) y contesta por socket si está conectado
  o por HTTP si no. Si el ack del socket no llega en 5 s o trae ERROR_INTERNO, se contesta por HTTP; si el servidor ya lo
  había recibido, el 404 se ignora.
- **Ubicación en el ping solo con un viaje iniciado** (mismo criterio que enciende el servicio). Fuera de turno se contesta
  igual (batería, GPS, red, versión) pero sin lat/lng: el aviso destacado justifica la ubicación por los viajes y §6.1 dice
  "solo durante el viaje"; mandarla fuera de turno quedaría fuera de lo aceptado (riesgo con la política de Google Play).
  **Pendiente de confirmar** con el negocio; si se quiere siempre, hay que ampliar el texto del aviso.
- Resultado: 200, 404 `COMANDO_NO_DISPONIBLE`, 400 y 401 → resuelto, no se repite. Sin red / 5xx → se vuelve a intentar si
  el servidor lo entrega otra vez antes de expirar (90 s).
- **El dedupe vive en memoria (6 h, tope 500 ids), sin tabla en Room.** El servidor nunca vuelve a entregar un comando ya
  respondido (`estado IN ('pendiente','entregado')` en `tomarComandosPendientes`), así que tras reiniciar el proceso no hay
  nada que recordar y no hace falta la migración a v6.
- Sin FCM (opcional y requiere Firebase en el servidor): con la app cerrada desde recientes y sin servicio, el ping solo se
  contesta cuando corre el trabajo periódico (≤ 15 min, normalmente después de los 90 s de expiración).

**Socket.IO (opcional, §5)**
- `io.socket:socket.io-client` 2.1.2 (excluyendo `org.json`, que ya trae Android). Usa métodos estáticos de OkHttp 3
  (`HttpUrl.parse`, `MediaType.parse`, `RequestBody.create`) que OkHttp 5.3.2 conserva; verificado con `javap` y con una
  prueba que conecta el cliente real contra un servidor Engine.IO simulado.
- Solo mientras corre el servicio de ubicación. Transporte `websocket`, token en `auth.token`, URL base sin `/app` (la de
  Ajustes en dev). Si la URL base tiene ruta (`https://host/gt/`), se conecta al origen con `path` `/gt/socket.io` para que
  el namespace siga siendo `/`.
- Usa el mismo pool de OkHttp que Retrofit pero sin interceptores (el token no va en header ni en la URL; no aparece en logs).
- La reconexión automática de la librería está apagada y la maneja la app: exponencial 2 s → 60 s con jitter (entre la
  mitad y el total del escalón), se reinicia tras una conexión buena, y un cambio de red reconecta de inmediato (corta la
  espera o la conexión vieja).
- `connect_error` "Sesión inválida" → no se reintenta; se valida la sesión con `GET /app/comandos` (si da 401, al login). Si
  HTTP sigue sirviendo, el socket queda apagado hasta que el servicio vuelva a iniciar. "No se pudo validar la sesión" →
  reintento con backoff.
- La librería no implementa `onClosing` de OkHttp: si un proxy cierra con un frame de cierre limpio, la desconexión se
  detecta por el timeout de ping de Engine.IO (≈ 45 s). Caídas de red y `disconnect` del servidor se detectan al momento.

## Fase 6 — Notas, incidencias y perfil

**Notas e incidencias en la cola de acciones**
- Van a `pending_actions` como cualquier acción del viaje (tipos `nota` e `incidencia`), con el cuerpo exacto armado al
  tocar "Enviar". **Sin migración de Room**: la tabla ya guarda el cuerpo JSON y el tipo.
- FIFO por viaje: una nota escrita después de un "Confirmar" que no se ha podido enviar espera detrás de él.
- No cambian el estatus (el estado efectivo las ignora) pero cuentan como "Pendiente de enviar" y en "Hay N datos sin
  enviar". Con 201 se borran sin recargar el viaje.
- Rechazo (400/403/404/409): queda la tarjeta "No se pudo enviar la nota / la incidencia" con el `message` del servidor.
  Con `CATALOGO_INVALIDO` los catálogos se recargan al volver a abrir Incidencias (se recargan siempre al abrirla, §3.4).
- **No son idempotentes y la API no tiene llave de idempotencia.** Si el servidor la guardó pero la respuesta se perdió
  (timeout), el reintento la duplica. Se prefiere un duplicado a perder una nota o incidencia.
- La nota no lleva fecha (el contrato no tiene ese campo): una nota escrita sin red queda con la hora en que llegó al
  servidor. La incidencia sí lleva `fecha`, `lat` y `lng` del momento de tocar "Enviar".

**Formularios (§4.5 y §4.6)**
- Pantallas completas al estilo de diálogo de pantalla completa de Material 3 (cerrar a la izquierda, "Enviar" a la
  derecha), abiertas desde los botones "Agregar nota" y "Reportar incidencia" del detalle, en **cualquier estatus**
  (también terminados y cancelados, §5.7). Al guardar vuelven al detalle con "Nota registrada" / "Incidencia registrada".
- Nota: 1–980 caracteres sin contar espacios al inicio y al final; el campo no deja escribir más de 980; contador.
- Incidencia: sin "Incidente formal", el tipo es obligatorio. Con él, causa y efecto son obligatorios y el tipo es opcional
  (se manda todo en el mismo request si hay ambos). Si se apaga el interruptor, causa y efecto no se envían aunque se
  hubieran elegido. Comentario opcional de hasta 300; vacío se omite.
- Sin catálogos en caché y sin red: aviso con "Reintentar". Con caché, un error de red al recargarlos no estorba.

**Perfil / Sesión (§4.7)**
- La pestaña "Inicio" pasó a ser **"Perfil"** (su TODO de la fase 1 lo indicaba) y la app ahora **abre en "Servicios"**:
  después del login el operador ve sus viajes del día (§3). Orden de la barra: Servicios, Registros, Perfil.
- Nombre y número de empleado salen de la sesión (funcionan sin red). Empresa, unidad, placas y último latido salen de
  `GET /app/yo` al abrir y con pull-to-refresh; sin red se muestra un aviso con "Reintentar" en lugar de vaciar la
  pantalla. La API no tiene foto: iniciales.
- Versión de la app, ID del dispositivo (los primeros 8 caracteres del `device_id` de la instalación) y URL del servidor
  (solo en builds de desarrollo; se cambia desde el login).
- Estado de permisos (ubicación precisa, todo el tiempo, GPS, notificaciones, ahorro de batería) con "Revisar permisos"
  (abre el asistente) y "Guía de ahorro de batería" según el fabricante (texto + dontkillmyapp.com).
- "Cerrar sesión" con el mismo diálogo y la misma lógica que el menú lateral (`LogoutUseCase`): si hay datos en cola intenta
  enviarlos hasta 10 s y luego cierra sesión.

## Fase 7 — Pulido y release

**Release y R8**
- `release`: R8 con ofuscación y reducción de código y recursos (`isMinifyEnabled`, `isShrinkResources`); mapping en
  `app/build/outputs/mapping/<variante>/mapping.txt` para subirlo a Play.
- Reglas propias (`proguard-rules.pro`): los DTO heredados de `data/model` se conservan completos porque Gson los lee por
  nombre de campo; `-dontwarn io.socket.**`; se quitan `Log.v/d` del release (los `Log.w/e` no llevan token ni coordenadas).
  Lo demás (Retrofit, OkHttp, kotlinx.serialization, Room, Hilt, WorkManager, MapLibre, Play Services) trae sus reglas.
- Revisado en el mapping de un `prodRelease` real: los DTO de kotlinx.serialization conservan el campo `Companion` y el
  método `serializer()` (los busca por reflexión el convertidor de Retrofit), `SyncWorker` conserva su nombre (WorkManager lo
  guarda en su base) y los servicios y receivers del manifest también.
- **No se ha ejecutado el APK de release en un teléfono**: falta instalarlo en un emulador o en un teléfono sin la app de
  pruebas (la firma distinta obliga a desinstalar la anterior).
- Firma: `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD` desde
  `local.properties`, `-P` o variables de entorno. Sin ellas el AAB sale sin firmar y Gradle avisa. Verificado con una llave
  desechable: `apksigner` y `jarsigner` validan el APK y el AAB.
- `checkProdReleaseConfig`: el release de `prod` no se arma si `BASE_URL_PROD` falta, no es HTTPS o es la de relleno.
- Las claves de build aceptan `-PCLAVE=valor` y variables de entorno además de `local.properties`, para CI.

**Accesibilidad y Material 3** (auditoría con la guía de android-ux)
- Títulos como encabezados para TalkBack (`heading()`): login, lista, detalle (ruta, resumen, paradas), asistente de
  permisos y perfil.
- Elementos compuestos leídos como uno (`mergeDescendants`): cada parada (número, estado, nombre, horas), filas del resumen,
  aviso de desconfirmado, tarjetas y filas de permisos del perfil.
- Áreas táctiles ≥ 48 dp en los botones nuevos; la barra del GPS anuncia los cambios (`liveRegion`).
- Sin colores ni radios fijos en las pantallas del operador: el chip, las tarjetas y los diálogos usan
  `MaterialTheme.shapes`; el verde de éxito y el punto de "estás aquí" del mapa salen del tema (claro y oscuro); las paradas
  pendientes usan `outline`.
- Textos de los diálogos compartidos, la barra inferior y el menú lateral pasaron a `strings.xml`.
- Pruebas de UI de Compose en la JVM (Robolectric) que comprueban encabezados, filas agrupadas, áreas táctiles, estados
  habilitado/deshabilitado y la región viva. En modo inspección el mapa muestra un recuadro, porque MapLibre necesita su
  librería nativa.
- Pendiente de revisar en teléfono (checklist de campo, sección 5): TalkBack real, texto al 200 % y tema oscuro.

**Documentación**
- `README.md`: configuración, flavors, prueba contra el backend local, arquitectura, pruebas, release y declaraciones de
  Play Console (ubicación en segundo plano, tipo de servicio, exclusión de batería, seguridad de los datos).
- `docs/CHECKLIST-CAMPO.md`: §13–§14 por teléfono, con columnas para anotar resultado, canal y segundos de "Probar
  conexión", y consumo de un turno.

## Notificación "Viaje no confirmado" (push de FCM)

**Contrato con el servidor.** Lo implementa el back; la app lo espera exactamente así:

```json
{
  "token": "<push_token del dispositivo>",
  "notification": {
    "title": "Viaje no confirmado",
    "body": "El viaje de la ruta <ruta> de las <HH:MM> no ha sido confirmado, da clic para confirmar"
  },
  "data": { "viaje_id": "252" },
  "android": { "priority": "high", "notification": { "channel_id": "trip_unconfirmed" } }
}
```

- Cuándo se manda (10 min después de la hora de confirmación sin confirmar) y los textos los decide el servidor.
- `viaje_id` va como texto: FCM solo acepta strings en `data`.
- Solo a dispositivos con sesión activa (`operador_dispositivos.sesion_id` no nulo): el servidor conserva el `push_token`
  después del logout.
- Recomendado: `android.notification.tag = "viaje-<id>"`, para que un reenvío reemplace al anterior en la bandeja (con la
  app abierta la app ya lo hace).

**En la app**
- Canal `trip_unconfirmed`, "Viajes sin confirmar", con **importancia 5** (`IMPORTANCE_MAX`; Android lo trata como alta:
  aviso emergente, sonido y vibración). Se crea al arrancar la app y en el manifest es el canal, ícono y color por defecto
  de FCM.
- App en segundo plano o cerrada: lo muestra Android con los textos del servidor. Al tocarlo abre `MainActivity` con
  `viaje_id` en los extras y la app abre el detalle del viaje (sin sesión, después del login).
- App abierta: FCM no lo muestra; lo arma la app con los mismos textos (tiene los suyos de respaldo). No lo muestra sin
  sesión ni si el viaje ya está confirmado en el estado efectivo (confirmado sin red, con la acción en la cola). Un aviso
  por viaje: si llega otro del mismo viaje, lo reemplaza.
- **Intent explícito en lugar de deep link**: ninguna otra app puede abrir esa pantalla y no hay un filtro de URL
  exportado. Es el mismo camino que ya usa la notificación del servicio de ubicación (`TripLaunch`).
- `push_token`: se pide a FCM al hacer login (máximo 3 s; sin token se entra igual) y va en `POST /app/login`. **Solo en el
  login** (decisión): la API no tiene otra forma de actualizarlo; si Firebase rota el token, los avisos vuelven con el
  siguiente login. Al cerrar la sesión (logout o 401) se invalida con `deleteToken`, para que otro operador en el mismo
  celular no reciba avisos ajenos.
- Proyecto Firebase: `usersqrcontrol` (el `google-services.json` de la app). El `FIREBASE_CREDENCIALES` del back debe ser
  de ese proyecto.
- Efecto colateral: con el token registrado, el back también manda por FCM el ping de "Probar conexión" (`data.tipo =
  ping`). La app lo ignora; lo siguen contestando el latido y el socket.
- Necesita el permiso de notificaciones, que ya pide el asistente.

## Feature flags por empresa

- Los manda el back, no Firebase. La app ya los lee de `GET /app/yo`, en un bloque opcional **propuesto** (el back aún no lo
  manda; `empresa` ya está ocupado por el nombre):

```json
"empresa_info": { "activa": true, "pasajeroQr": true, "directions": false }
```

- Por ahora solo se aplica `pasajeroQr`: en `false` desaparece toda la sección de pasajeros a bordo (contador, QR, sin QR y
  descenso) y se cierra el escáner. `activa` y `directions` se guardan pero no cambian nada.
- Campo o bloque ausente = valor por defecto de la app (`pasajeroQr` encendido, como hasta hoy).
- Se actualiza al iniciar sesión, cada vez que la app pasa a primer plano y al abrir o recargar Perfil. Se guarda con la
  sesión (cifrada): sin red vale lo último recibido y al cerrar sesión se borra.
- Para otra bandera: un valor en `FeatureFlag` y su caso en `FeatureFlagResolver`.

## Pendientes

- Back: mandar `empresa_info` en `GET /app/yo` (o avisar si será otro nombre o endpoint; se cambia en `OperatorProfileDto`).

- Migración a AGP 9.1 / compileSdk 37 para Compose 1.12 (requiere actualizar Android Studio).
- Teléfono de "Llamar a monitoreo" (sin número por ahora).
- Probar en dispositivos reales el reinicio del servicio tras reiniciar el teléfono (Android 14–16) y anotar en qué casos
  hace falta la notificación de "reanudar".
- **URL de producción** (`BASE_URL_PROD`): sin ella no se arma el release de prod.
- Llave de subida y alta en Play Console con sus declaraciones (README → "Release").
- Probar el APK de release (R8) en un teléfono antes de subirlo.
- Llenar `docs/CHECKLIST-CAMPO.md` en los teléfonos de la flota.
- Confirmar si "Probar conexión" fuera de turno debe incluir ubicación (hoy no; ver fase 5).
- Back: enviar el push "Viaje no confirmado" con el contrato de arriba y probarlo en un teléfono real (app abierta, en
  segundo plano y cerrada desde recientes).
- Medir en campo "Probar conexión" por canal (latido ≤ 60 s, socket 1–2 s) y el consumo de datos del socket.
