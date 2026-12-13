package jsapps.qr.lector.testing

/** `GET /app/viajes` y `GET /app/catalogos` literales de APP-OPERADOR-API.md §3.4–3.5, más variantes reales. */
object TripFixtures {

    const val VIAJES_OK = """
[
  {
    "id": 252,
    "fecha": "2026-11-04",
    "estatus": "programado",
    "estatus_nombre": "Programado",
    "desconfirmado": false,
    "ruta_id": 7,
    "ruta": "Apodaca - Planta Norte",
    "cliente": "Industrias Demo",
    "tipo": "Entrada",
    "unidad_id": 1,
    "unidad": "MTY-101",
    "placas": "ABC-123",
    "hora_programada_inicio": "2026-11-04T10:00:00",
    "hora_programada_fin": "2026-11-04T11:00:00",
    "hora_confirmacion": null,
    "hora_banderazo": null,
    "hora_inicio": null,
    "hora_fin": null,
    "pasajeros_reportados": null,
    "km_recorrido": null,
    "trazo": [[25.7466, -100.3611], [25.7266, -100.3511]],
    "kilometros": 18.5,
    "duracion_minutos": 55,
    "paradas": [
      { "id": 31, "orden": 1, "nombre": "Plaza Apodaca", "referencia": "Frente al OXXO",
        "lat": 25.7466, "lng": -100.3611, "hora_estimada": "10:05", "hora_llegada": null }
    ]
  }
]
"""

    const val VIAJES_ERROR_FECHA =
        """{ "message": "fecha: formato YYYY-MM-DD", "codigo": "DATOS_INVALIDOS", "errores": [] }"""

    const val CATALOGOS_OK = """
{
  "incidencia_tipos": [ { "id": 1, "clave": "trafico", "nombre": "Tráfico pesado" } ],
  "incidente_causas": [ { "id": 4, "clave": "falla_unidad", "nombre": "Falla de la unidad" } ],
  "incidente_efectos": [ { "id": 2, "clave": "retraso", "nombre": "Retraso" } ]
}
"""

    /** Viaje en curso con dos paradas en desorden, una registrada; sin trazo y con un estatus por nombre. */
    fun trip(
        id: Long,
        date: String,
        status: String = "en_curso",
        arrivedAt: String? = "$date" + "T07:12:00",
        unconfirmed: Boolean? = false,
    ) = """
  {
    "id": $id, "fecha": "$date", "estatus": "$status", "estatus_nombre": "En curso",
    "desconfirmado": ${unconfirmed ?: "null"},
    "ruta_id": 3, "ruta": "Escobedo - Planta Sur", "cliente": "Industrias Demo", "tipo": "Salida",
    "unidad_id": null, "unidad": null, "placas": null,
    "hora_programada_inicio": "${date}T07:00:00", "hora_programada_fin": "${date}T08:00:00",
    "hora_confirmacion": "${date}T06:40:00", "hora_banderazo": "${date}T06:55:00",
    "hora_inicio": ${arrivedAt?.let { "\"$it\"" } ?: "null"}, "hora_fin": null,
    "pasajeros_reportados": null, "km_recorrido": null,
    "trazo": null, "kilometros": null, "duracion_minutos": null,
    "paradas": [
      { "id": 12, "orden": 2, "nombre": null, "referencia": null, "lat": 25.70, "lng": -100.30,
        "hora_estimada": "07:30", "hora_llegada": null },
      { "id": 11, "orden": 1, "nombre": "Glorieta", "referencia": "Junto al puente", "lat": 25.71, "lng": -100.31,
        "hora_estimada": "07:10", "hora_llegada": ${arrivedAt?.let { "\"$it\"" } ?: "null"} }
    ]
  }"""

    fun list(vararg trips: String) = trips.joinToString(prefix = "[", postfix = "]", separator = ",")
}
