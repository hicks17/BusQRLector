# Reglas propias de la app. Retrofit, OkHttp, kotlinx.serialization, Room, Hilt, WorkManager, MapLibre, ML Kit y Play
# Services traen las suyas en sus artefactos (consumer rules); aquí solo va lo que esas no cubren.

# Trazas de errores legibles con mapping.txt (Play Console las desofusca al subir el mapping).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Funciones heredadas (versión, OTP, pasajeros) que usan Gson: lee los campos por nombre y por reflexión, así que los
# DTO no se pueden renombrar ni podar. ApiResponse<T> además necesita sus genéricos.
-keepattributes Signature
-keep class jsapps.qr.lector.data.model.** { *; }

# Socket.IO / Engine.IO (canal opcional de comandos): sin reflexión, pero referencian clases que no usamos.
-dontwarn io.socket.**

# Logs de depuración fuera del release. Los Log.w/e se quedan (no llevan token ni coordenadas).
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
