# Checklist de pruebas de campo — App del operador

Basado en APP-OPERADOR-NATIVA.md §13 (criterios de aceptación) y §14. Se llena **por teléfono** con el build que se va a
liberar (`prodRelease`, firmado y con R8) o, mientras no haya servidor de producción, con `devRelease` contra el backend de
pruebas.

## Teléfonos

Anota cada teléfono una vez y usa su letra en las columnas de resultados.

| Letra | Marca y modelo | Android | Ahorro de batería del fabricante | Versión de la app | Fecha |
|---|---|---|---|---|---|
| A | Samsung (gama media) | | | | |
| B | Xiaomi / Redmi | | | | |
| C | Motorola | | | | |
| D | Huawei / Honor (si la flota los usa) | | | | |
| E | Oppo / Realme | | | | |

Marca cada celda con ✅ (pasó), ❌ (falló; anota qué viste) o — (no aplica).

## Preparación

- [ ] Instalar el build a probar (sin datos previos de la app) y entrar con un operador real o demo.
- [ ] Completar el asistente de permisos: notificaciones, aviso destacado, ubicación precisa, "Permitir todo el tiempo",
      excluir del ahorro de batería y seguir la guía del fabricante.
- [ ] Tener abierta la web de monitoreo (Centro de control y Rastreo GPS → Líneas y celulares).

## 1. Sesión y viajes

| # | Prueba | Esperado | A | B | C | D | E |
|---|---|---|---|---|---|---|---|
| 1.1 | Login correcto / PIN incorrecto / acceso desactivado | Entra / mensaje del servidor tal cual | | | | | |
| 1.2 | Número de empleado en varias empresas | Pide el número de empresa y entra | | | | | |
| 1.3 | Lista de viajes de hoy y de mañana | Coincide con la programación web | | | | | |
| 1.4 | Modo avión y abrir la lista | Viajes guardados con "Sin conexión — datos de HH:MM" | | | | | |
| 1.5 | Confirmar → Iniciar recorrido → paradas → Finalizar | La web cambia el estatus y el historial dice "App del operador" | | | | | |
| 1.6 | Las mismas acciones en modo avión y luego con red | Se ven aplicadas al instante; al volver la red llegan en orden con su hora real | | | | | |
| 1.7 | Viaje desconfirmado por monitoreo | Sin "Confirmar"; aviso "Desconfirmado por monitoreo" | | | | | |
| 1.8 | Operar un viaje de otro operador (reasignarlo en la web con la app abierta) | Mensaje claro y la lista se recarga | | | | | |
| 1.9 | Viaje que cruza medianoche | Sigue visible en "Hoy" mientras esté activo | | | | | |
| 1.10 | Finalizar con km sugeridos por GPS | "Medido por GPS: X km — Usar"; resumen con "estimado" si el servidor no tiene km | | | | | |

## 2. Ubicación

| # | Prueba | Esperado | A | B | C | D | E |
|---|---|---|---|---|---|---|---|
| 2.1 | Recorrido de 30 min con **pantalla apagada** | Pin en movimiento en la web con ≤ 15–20 s de retraso | | | | | |
| 2.2 | App **cerrada desde recientes** a mitad de viaje | La notificación sigue y la web sigue recibiendo puntos | | | | | |
| 2.3 | **Reiniciar el teléfono** a mitad de viaje | Reanuda solo, o aparece "Ubicación en pausa — toca para reanudar". **Anota cuál** | | | | | |
| 2.4 | **Modo avión 10 min** durante el recorrido | Barra amarilla con puntos en cola; al volver la red el recorrido queda completo y sin duplicados | | | | | |
| 2.5 | Detenido más de 2 min y luego en marcha | En la web los puntos bajan a 1 por minuto y vuelven a cada 10 s | | | | | |
| 2.6 | Túnel o zona urbana densa | Sin saltos raros en el trazo | | | | | |
| 2.7 | Finalizar el último viaje iniciado | Desaparece la notificación y la barra queda gris | | | | | |
| 2.8 | Monitoreo cancela el viaje en curso y se recarga | El servicio se detiene | | | | | |
| 2.9 | Quitar "Permitir todo el tiempo" desde Ajustes durante el viaje | Barra roja con "Revisar"; Perfil lo marca como "Falta" | | | | | |

## 3. Latido, reloj y comandos

| # | Prueba | Esperado | A | B | C | D | E |
|---|---|---|---|---|---|---|---|
| 3.1 | GPS apagado desde el panel rápido | Barra roja "GPS apagado"; la web muestra "GPS apagado" en ≤ 1 min | | | | | |
| 3.2 | Batería < 15 % sin cargar | La web muestra "Batería baja" | | | | | |
| 3.3 | Teléfono apagado | La web muestra "Sin señal hace X min" a los 5 min | | | | | |
| 3.4 | Reloj del teléfono adelantado 5 min (hora automática apagada) | Barra roja "Revisa la fecha y hora del teléfono"; al corregirla desaparece al momento | | | | | |

**Probar conexión** (desde la web; anota el canal que respondió y los segundos):

| # | Situación | Esperado | A | B | C | D | E |
|---|---|---|---|---|---|---|---|
| 3.5 | Primer plano, con viaje | Socket, 1–2 s, con ubicación | | | | | |
| 3.6 | Segundo plano, con viaje | Socket o latido, ≤ 60 s | | | | | |
| 3.7 | Pantalla bloqueada 10 min, con viaje | ≤ 60 s | | | | | |
| 3.8 | Sin datos y luego con datos **antes** de 90 s | Responde | | | | | |
| 3.9 | Sin datos y luego con datos **después** de 90 s | La web marca "Sin respuesta" | | | | | |
| 3.10 | Ahorro de batería del fabricante activo | Anotar si responde y en cuánto | | | | | |
| 3.11 | Tras reiniciar el teléfono con viaje | Anotar | | | | | |
| 3.12 | Sin viaje, al abrir la app | Responde sin ubicación | | | | | |
| 3.13 | Pulsar "Probar conexión" dos veces seguidas | Cada comando se contesta una sola vez | | | | | |

## 4. Notas, incidencias y perfil

| # | Prueba | Esperado | A | B | C | D | E |
|---|---|---|---|---|---|---|---|
| 4.1 | Nota con red | Aparece en el viaje en la web con el prefijo `[App operador]` | | | | | |
| 4.2 | Nota e incidencia en modo avión | "Pendiente de enviar"; llegan una sola vez al volver la red | | | | | |
| 4.3 | Incidencia rápida | En la web con tipo, comentario, hora y ubicación | | | | | |
| 4.4 | Incidente formal | En el módulo de Incidentes con causa y efecto | | | | | |
| 4.5 | Nota en un viaje terminado | Se acepta | | | | | |
| 4.6 | Perfil sin red | Nombre y número de empleado visibles, aviso de error | | | | | |
| 4.7 | Cerrar sesión con datos en cola | Avisa "Hay N datos sin enviar", intenta enviarlos y vuelve al login; el servicio se detiene | | | | | |
| 4.8 | Desactivar el acceso del operador desde la web con la app abierta | Vuelve al login con el mensaje del servidor en la siguiente llamada; el servicio se detiene | | | | | |

## 5. Accesibilidad

| # | Prueba | Esperado | A | B | C | D | E |
|---|---|---|---|---|---|---|---|
| 5.1 | TalkBack en la lista y el detalle | Lee títulos como encabezados, cada parada como un solo elemento y la barra del GPS al cambiar | | | | | |
| 5.2 | Texto al 200 % (Ajustes → Tamaño de fuente) | Nada se corta; los botones siguen visibles | | | | | |
| 5.3 | Tema oscuro | Todo legible, mapa incluido | | | | | |

## 6. Consumo de un turno completo

| | A | B | C | D | E |
|---|---|---|---|---|---|
| Duración del turno (h) | | | | | |
| Batería al inicio / al final (%) | | | | | |
| Datos móviles de la app (MB, Ajustes → Uso de datos) | | | | | |

## Ya cubierto por pruebas automáticas

No hace falta repetirlo en campo, pero si algo de lo anterior falla, revisa primero estas pruebas:
- Máquina del botón principal, cola FIFO por viaje y respuestas 2xx/4xx/401/5xx.
- Lotes de puntos (413 → dividir, 400 → descartar) y filtro de precisión.
- Frecuencias adaptativas y km por GPS.
- Deduplicación de comandos y backoff del socket.
- Desfase del reloj.
- Migraciones de Room.
- Semántica de accesibilidad de las pantallas principales.
