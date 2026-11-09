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
- La sección heredada de pasajeros a bordo se muestra con el viaje en `en_traslado` / `en_curso`.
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

## Pendientes

- Migración a AGP 9.1 / compileSdk 37 para Compose 1.12 (requiere actualizar Android Studio).
- Teléfono de "Llamar a monitoreo" (sin número por ahora).
- Probar en dispositivos reales el reinicio del servicio tras reiniciar el teléfono (Android 14–16) y anotar en qué casos
  hace falta la notificación de "reanudar".
- **URL de producción** (`BASE_URL_PROD`): sin ella no se arma el release de prod.
- Llave de subida y alta en Play Console con sus declaraciones (README → "Release").
- Probar el APK de release (R8) en un teléfono antes de subirlo.
- Llenar `docs/CHECKLIST-CAMPO.md` en los teléfonos de la flota.
- Confirmar si "Probar conexión" fuera de turno debe incluir ubicación (hoy no; ver fase 5).
- Medir en campo "Probar conexión" por canal (latido ≤ 60 s, socket 1–2 s) y el consumo de datos del socket.
