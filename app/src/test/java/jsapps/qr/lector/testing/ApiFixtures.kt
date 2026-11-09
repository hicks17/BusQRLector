package jsapps.qr.lector.testing

/** JSON literales de APP-OPERADOR-API.md (y de los mensajes reales del servidor donde el documento no los trae). */
object ApiFixtures {

    const val LOGIN_OK = """
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "expira_en": "30d",
  "operador": { "id": 1, "numero_empleado": "MTY-OP01", "nombre": "Juan Pérez López", "empresa_id": 1 },
  "dispositivo_id": 3,
  "config": {
    "lote_maximo": 500,
    "precision_maxima_m": 50,
    "intervalo_movimiento_s": 10,
    "intervalo_detenido_s": 60,
    "intervalo_envio_s": 15,
    "intervalo_latido_s": 60
  }
}
"""

    const val LOGIN_TOKEN = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."

    const val CREDENCIALES_INVALIDAS =
        """{ "message": "Número de empleado o contraseña incorrectos", "codigo": "CREDENCIALES_INVALIDAS" }"""

    const val ACCESO_DESACTIVADO =
        """{ "message": "Tu acceso a la app está desactivado. Contacta a tu supervisor.", "codigo": "ACCESO_DESACTIVADO" }"""

    const val EMPRESA_SUSPENDIDA = """{ "message": "La empresa está suspendida", "codigo": "EMPRESA_SUSPENDIDA" }"""

    const val EMPRESA_REQUERIDA =
        """{ "message": "El número de empleado existe en varias empresas; manda empresa_id", "codigo": "EMPRESA_REQUERIDA" }"""

    const val DATOS_INVALIDOS =
        """{ "message": "device_id: String must contain at least 4 character(s)", "codigo": "DATOS_INVALIDOS", "errores": [ { "...": "..." } ] }"""

    /** Mensaje real de api/src/middlewares/authOperador.js. */
    const val SESION_CERRADA =
        """{ "message": "La sesión fue cerrada o el acceso a la app está desactivado", "codigo": "SESION_CERRADA" }"""

    /** Código real del servidor que no está en APP-OPERADOR-API.md (ver DECISIONES.md). */
    const val SUSCRIPCION_SUSPENDIDA =
        """{ "message": "La cuenta de tu empresa está suspendida. Contacta a tu supervisor.", "codigo": "SUSCRIPCION_SUSPENDIDA" }"""

    const val LOGOUT_OK = """{ "message": "Sesión cerrada" }"""

    const val YO_OK = """
{
  "id": 1, "numero_empleado": "MTY-OP01", "nombre": "Juan Pérez López", "celular": "8110000001",
  "empresa_id": 1, "empresa": "Transportes del Norte",
  "unidad_id": 1, "unidad": "MTY-101", "placas": "ABC-123",
  "dispositivo_id": 3, "device_id": "3f2a7c1e-9b0d-4c55-8a51-0d6b2f6a9e10",
  "ultimo_latido": "2026-11-04T09:20:11"
}
"""

    const val YO_NULLS = """
{
  "id": 1, "numero_empleado": "MTY-OP01", "nombre": "Juan Pérez López", "celular": null,
  "empresa_id": 1, "empresa": "Transportes del Norte",
  "unidad_id": null, "unidad": null, "placas": null,
  "dispositivo_id": 3, "device_id": "3f2a7c1e-9b0d-4c55-8a51-0d6b2f6a9e10",
  "ultimo_latido": null
}
"""
}
