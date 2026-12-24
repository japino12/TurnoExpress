# API de reservas

Las operaciones requieren una sesión de cliente y, en POST, token CSRF. No se aceptan como fuente de autoridad los identificadores de cliente, precios, duraciones ni estados enviados por el navegador.

| Método | Ruta | Operación |
| --- | --- | --- |
| POST | `/api/mis-citas` | Confirmar una cita en un inicio disponible. |
| GET | `/api/mis-citas?despuesDe=0` | Listar exclusivamente las citas del cliente, 50 por página. |
| POST | `/api/mis-citas/{citaId}/cancelar` | Cancelar una cita propia confirmada que aún no haya comenzado. |

El listado GET incluye, además de los campos de la cita, `negocio`, `servicio`, `profesional` y `zonaHoraria`. Son los nombres y zona actuales; precio y duración siguen siendo los acordados al reservar. La consulta incluye citas de servicios inactivos y no devuelve correos ni datos del cliente.

Ejemplo de solicitud (la hora debe corresponder a un resultado de disponibilidad y ser futura):

```json
{"negocioId":1,"empleadoId":2,"servicioId":3,"inicioUtc":"2026-12-28T14:00:00Z"}
```

Respuesta 201 ilustrativa:

```json
{"id":4,"negocioId":1,"empleadoId":2,"servicioId":3,"inicioUtc":"2026-12-28T14:00:00Z","finUtc":"2026-12-28T14:30:00Z","estado":"confirmada","precio":25000.00,"moneda":"COP","duracionMinutos":30}
```

El precio, moneda y duración se copian del catálogo en el momento de confirmar. El cliente no puede marcar el estado ni cambiar esos valores. El servidor inicia una transacción y toma bloqueos de negocio, empleado, cliente y servicio/asignación; luego consulta disponibilidad con aislamiento READ COMMITTED y confirma únicamente si el inicio solicitado sigue libre. Los cambios de horario y asignación utilizan el mismo bloqueo de empleado. Un turno cancelado se conserva y deja de ocupar la agenda; cancelar de nuevo una cita ya cancelada no modifica los datos. Una cita iniciada o en un estado distinto de confirmada/cancelada no puede cancelarse con esta ruta.

| Código | Significado |
| --- | --- |
| 200 | Consulta o cancelación correcta. |
| 201 | Reserva confirmada. |
| 400 | Identificadores o fecha incorrectos. |
| 401/403 | Sesión requerida, permiso o CSRF inválidos. |
| 404 | Oferta, cita propia o recurso no disponible (incluidas citas ajenas). |
| 409 | Horario no disponible o transición de estado inválida. |
| 503 | No se pudo completar la operación de base de datos; consultar nuevamente antes de reintentar. |

## Pruebas

`mvn -Pmysql verify` ejecuta las pruebas automatizadas. Con las variables de integración `TE_TEST_DB_URL`, `TE_TEST_DB_USER` y `TE_TEST_DB_PASSWORD` las pruebas de catálogo/agenda verifican el flujo secuencial con tablas temporales clonadas, sin insertar en las tablas permanentes.

La prueba `ReservasConcurrentesMariaDBTest` requiere además `TE_TEST_CONCURRENCY=1` y autorización para crear y eliminar un esquema aislado de prueba. Crea un nombre aleatorio `te_test_reservas_...`, instala el esquema inicial allí, simula dos conexiones independientes intentando reservar el mismo turno y elimina únicamente ese esquema al finalizar. No debe ejecutarse en servidores de producción. Comprueba que haya una sola cita confirmada.

Pendiente: verificación de correo y límites de creación de citas, disponibilidad avanzada (ausencias y cambios de zona horaria), recordatorios, gestión privada de citas por negocio e idempotencia explícita de solicitudes. No hay cobros reales ni política de devolución implementados.
