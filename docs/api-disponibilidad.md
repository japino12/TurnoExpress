# API de disponibilidad

Primera consulta pública de TurnoExpress. Solo lee la agenda; no crea ni confirma reservas.

## Solicitud HTTP

```http
GET /api/disponibilidad?negocioId=1&empleadoId=2&servicioId=3&fecha=2026-12-28
```

Los identificadores deben corresponder a registros activos del mismo negocio y a una asignación activa de servicio al empleado. La fecha es un día de la zona horaria del negocio y debe estar entre ayer y 90 días después del día actual en UTC (margen para zonas horarias). Solo se devuelven horas futuras. El ejemplo usa identificadores y fecha ilustrativos.

## Respuesta 200

```json
{
  "fecha": "2026-12-28",
  "pasoMinutos": 15,
  "iniciosUtc": ["2026-12-28T14:15:00Z", "2026-12-28T14:30:00Z"]
}
```

Los inicios se expresan en UTC. El frontend deberá convertirlos a la zona horaria del negocio para mostrarlos. Una lista vacía significa que no hay horas disponibles, no un error. Los ejemplos no representan citas reales.

| Estado | Significado |
| --- | --- |
| 200 | Consulta correcta, incluso si no hay horas libres. |
| 400 | Parámetros ausentes, mal formados o fuera del rango permitido. |
| 404 | No existe una combinación activa de negocio, empleado y servicio. |
| 503 | La agenda no se puede calcular en este momento. |

El paso de 15 minutos se determina en el servidor. La respuesta no incluye datos de clientes, citas ni razones de bloqueo. Las consultas SQL usan parámetros y filtran por negocio. Las respuestas de la consulta indican que no deben almacenarse en caché. Los errores de SQL no exponen detalles al cliente.

Pendiente: límites de peticiones y observabilidad, autenticación para operaciones privadas, y reserva transaccional que compruebe nuevamente la disponibilidad antes de guardar. La disponibilidad por sí sola no garantiza una reserva.
