# App del operador — Gestión Transporte

App nativa Android del **operador (chofer)** de Gestión Transporte. Con ella el operador ve sus viajes del día, los
confirma, inicia y finaliza, registra paradas, notas e incidencias, y **comparte la ubicación del celular durante el viaje**:
el GPS del teléfono es la única fuente de ubicación de las unidades.

- Contrato de la API: `APP-OPERADOR-API.md` · alcance y reglas: `APP-OPERADOR-NATIVA.md` (en el repositorio del backend,
  `gestion-transporte`).
- Decisiones y supuestos de esta implementación: [DECISIONES.md](DECISIONES.md).
- Pruebas en campo antes de liberar: [docs/CHECKLIST-CAMPO.md](docs/CHECKLIST-CAMPO.md).

## Requisitos

| | |
|---|---|
| Android Studio | 2025.2 o posterior (trae el JDK 21 que usa Gradle) |
| AGP / Kotlin | 8.13.2 / 2.2.0 |
| SDK | compileSdk y targetSdk 36, minSdk 26 (Android 8.0) |
| Backend | `gestion-transporte` corriendo (`npm run dev`, API en el puerto 8020) |

Desde la terminal, Gradle necesita un JDK. Si no hay uno instalado, usa el de Android Studio:

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
```

## Configuración

Los valores de **build** van en `local.properties` (no se sube a git). También se aceptan como `-PCLAVE=valor` o variable de
entorno, que tienen prioridad (útil en CI). El token y la sesión **no** van aquí: son datos de ejecución y se guardan
cifrados en el teléfono (DataStore + Keystore).

| Clave | Para qué | Por defecto |
|---|---|---|
| `BASE_URL_DEV` | URL base del backend en el flavor `dev`, sin `/app` | `http://10.0.2.2:8020/` (emulador → tu Mac) |
| `BASE_URL_PROD` | URL base **https** del servidor de producción, sin `/app` | sin valor: el release de `prod` no se arma |
| `MAP_STYLE_URL` | Estilo del mapa (MapLibre) | `https://tiles.openfreemap.org/styles/liberty` |
| `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD` | Llave de subida para firmar el release | sin valor: AAB sin firmar |
| `apiUrl`, `storeUrl`, `appVersion` | Funciones heredadas (QR, pasajeros, versión) que se conectarán más adelante | — |

Ejemplo:

```properties
BASE_URL_DEV=http://192.168.1.50:8020/
BASE_URL_PROD=https://transporte.miempresa.com/
```

### Flavors

| Flavor | Servidor | Tráfico sin cifrar | Cambiar URL desde la app |
|---|---|---|---|
| `dev` | `BASE_URL_DEV` | Permitido | Sí, desde el login (ícono de servidor) |
| `prod` | `BASE_URL_PROD` | Bloqueado (solo HTTPS) | No |

## Probar contra el backend local

1. En el backend: `npm run dev` (API en `http://localhost:8020`, PostgreSQL en Docker).
2. Emulador: deja `BASE_URL_DEV` sin cambiar (`10.0.2.2` es tu Mac). Celular físico: usa la IP de tu Mac en la red local,
   en `BASE_URL_DEV` o desde el login.
3. Instala `devDebug` y entra con un operador demo: `MTY-OP01`…`MTY-OP06`, `ALI-OP1`, `QRO-OP01`…`QRO-OP05`, PIN `1234`.
4. Web de monitoreo: `monitor@norte.demo` / `Demo123!` → Centro de control; Rastreo GPS → Líneas y celulares.
5. `npm --prefix api run demo:hoy` regenera los viajes de hoy. Para mover el GPS del emulador carga una ruta GPX/KML en
   Extended controls → Location.

## Arquitectura

Una sola app (`:app`) con paquetes por función y capas `presentation → domain → data`. La UI lee siempre de Room; la red
solo actualiza la caché. Los errores se convierten en `DataError` (tipado por el `codigo` del servidor) en el repositorio;
la UI nunca ve DTO ni HTTP.

| Paquete | Contenido |
|---|---|
| `core/common` | `AppResult`, `DataError`, `ApiErrorCode`, `ServerTime` (zona America/Mexico_City), relojes |
| `core/network` | Retrofit + OkHttp + kotlinx.serialization, token, URL del servidor, `ApiCaller` (401 global) |
| `core/session` | Sesión cifrada (DataStore + Keystore), `SessionManager` y sus listeners de inicio y cierre |
| `core/database` | Room v5: caché `trips`/`stops`/`catalogs`, colas `pending_actions` y `location_points` |
| `core/device` | Estado de permisos, GPS, batería y red |
| `feature/auth` | Login, `GET /app/yo`, logout |
| `feature/trips` | Viajes del día, detalle, máquina del botón principal, cola de acciones, notas e incidencias |
| `feature/catalogs` | Catálogos de incidencias en caché |
| `feature/location` | Foreground Service de ubicación, frecuencias adaptativas, cola y envío de puntos, permisos, indicador del GPS |
| `feature/device` | Latido, reloj desfasado, comandos remotos (`ping`) y Socket.IO |
| `feature/profile` | Perfil / Sesión |
| `feature/push` | Avisos push de FCM ("Viaje no confirmado"): canal, notificación y registro del token |
| `work` | Sincronización: acciones → puntos → latido, WorkManager con backoff, disparadores por red |
| `data`, `domain`, `presentation/screens` | Funciones heredadas (QR, pasajeros, registros, OTP) que se conectarán más adelante |

Stack: Kotlin, Jetpack Compose (Material 3), Navigation 3, Hilt, Coroutines/Flow, Room, DataStore, WorkManager,
FusedLocationProvider, MapLibre, Socket.IO client 2.x, Firebase Cloud Messaging.

## Pruebas

```bash
./gradlew :app:testDevDebugUnitTest :app:testProdDebugUnitTest   # unitarias (JVM + Robolectric)
./gradlew :app:lintDevDebug
./gradlew :app:connectedDevDebugAndroidTest                       # instrumentadas: emulador
```

- Las unitarias cubren mapeo de errores, máquina de estados, cola y lotes, frecuencias adaptativas, deduplicación de
  comandos, km por GPS, migraciones de Room, red con MockWebServer usando los JSON literales del contrato, el cliente de
  Socket.IO contra un servidor Engine.IO simulado, y la semántica de accesibilidad de las pantallas (Compose + Robolectric).
- Las instrumentadas (DAO de Room, Keystore, login con Compose UI Test) corren en emulador. **`connectedAndroidTest`
  desinstala la app al terminar**: no lo corras en un teléfono que tenga la app con datos reales.

## Release

### 1. Llave de subida (una sola vez)

```bash
keytool -genkeypair -v -keystore ~/llaves/operador-upload.jks -alias upload \
  -keyalg RSA -keysize 2048 -validity 10000
```

Guárdala fuera del repositorio con su contraseña en un gestor de secretos. En Play Console activa **Play App Signing**:
Google firma lo que se instala y esta llave solo sirve para subir.

### 2. Configurar y generar el AAB

```properties
# local.properties (o variables de entorno en CI)
BASE_URL_PROD=https://transporte.miempresa.com/
RELEASE_STORE_FILE=/Users/yo/llaves/operador-upload.jks
RELEASE_STORE_PASSWORD=…
RELEASE_KEY_ALIAS=upload
RELEASE_KEY_PASSWORD=…
```

```bash
./gradlew :app:bundleProdRelease
```

- Salida: `app/build/outputs/bundle/prodRelease/app-prod-release.aab`.
- Sube también `app/build/outputs/mapping/prodRelease/mapping.txt` (Play lo usa para desofuscar los errores).
- El release usa R8 (ofuscación y reducción de código y recursos). El build falla si `BASE_URL_PROD` falta o no es HTTPS,
  y avisa si falta la llave.
- Antes de cada versión sube `versionCode` (y `versionName`) en `app/build.gradle.kts`.

### 3. Declaraciones en Play Console

| Qué | Por qué |
|---|---|
| Ubicación en segundo plano (formulario + video) | `ACCESS_BACKGROUND_LOCATION`: el video debe mostrar el aviso destacado y el envío de ubicación con la app cerrada durante un viaje |
| Tipo de servicio en primer plano `location` | Exigido para apps con targetSdk 34+ |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Rastreo de flota durante el viaje; si Play lo rechaza, se quita y el paso abre la lista general de optimización |
| Seguridad de los datos | Ubicación precisa (durante el viaje y en "Probar conexión" con viaje iniciado), ID de la instalación (`device_id`) y token de notificaciones (FCM), estado del dispositivo (batería, red); cifrado en tránsito; sin venta ni uso publicitario |
| Política de privacidad | URL pública que explique lo anterior |

## Limitaciones conocidas

Están detalladas en [DECISIONES.md](DECISIONES.md) → "Pendientes". Las principales:

- El reinicio automático del servicio tras reiniciar el teléfono (Android 14–16) debe confirmarse en dispositivos reales.
  Si el sistema no lo permite, aparece la notificación "Ubicación en pausa — toca para reanudar".
- "Llamar a monitoreo": la API no da teléfono; el botón no se muestra hasta tener el número.
- Sin FCM, "Probar conexión" con la app cerrada desde recientes y sin viaje se contesta solo cuando corre el trabajo
  periódico (cada 15 min).
- Migración a AGP 9.1 / compileSdk 37 (Compose 1.12) pendiente: requiere actualizar Android Studio.
