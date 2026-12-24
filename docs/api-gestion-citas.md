# Gestion de citas del negocio

Requiere sesion de cliente y membresia activa con rol PROPIETARIO en el negocio solicitado. Conocer un identificador no concede acceso. Se responde 404 para recursos ajenos o no disponibles.

## Consulta

`GET /api/mis-negocios/{negocioId}/citas`

- `desde` y `hasta`: fechas locales ISO (`2026-12-28`). Sin fechas se consulta hoy segun la zona horaria del negocio. Si solo se incluye `desde`, se consulta ese dia. Maximo 91 dias incluidos.
- `empleadoId`: opcional, debe pertenecer al negocio; permite consultar historicos de antiguos empleados.
- `estado`: opcional, `confirmada`, `cancelada`, `completada` o `inasistencia`.
- `despuesDe`: cursor de ID, por defecto 0. Orden ascendente por ID de reserva; hasta 50 resultados. Repetir los filtros con `siguiente` si no es nulo.

La respuesta contiene `desde`, `hasta`, `zonaHoraria`, `citas` y `siguiente`. Cada elemento contiene `cita` (datos y precio acordados), `cliente`, `profesional` y `servicio` (nombres actuales). No incluye correo ni credenciales. Las fechas de inicio y fin de cita se mantienen en UTC. Para visualizar la agenda, la interfaz puede agrupar y ordenar por hora local.

## Actualizacion de estado

`PATCH /api/mis-negocios/{negocioId}/citas/{citaId}/estado`

Enviar token CSRF con la sesion y JSON, por ejemplo `{"estado":"completada"}`.

- Confirmada → cancelada: solo antes del inicio; libera la hora.
- Confirmada → completada o inasistencia: solo desde la hora de fin.
- Repetir el mismo estado final es idempotente; no se admite reactivar ni modificar estados finales.
- El precio, duracion, cliente, servicio y empleado no se pueden editar desde esta operacion.

La respuesta es el elemento actualizado. Respuestas: 200, 400 (datos invalidos), 401 (sin sesion), 403 (sin CSRF o rol de sesion), 404 (negocio/cita ajenos), 409 (transicion no permitida), 503 (base no disponible).

La actualizacion se realiza en una transaccion con comprobacion de propiedad y bloqueo de la agenda del empleado. Se conserva la cita. Se registra el resultado de la solicitud en el log de aplicacion sin datos de contacto; una auditoria persistente con actor y retencion sigue pendiente. La gestion de citas por empleados no propietarios tambien queda pendiente.
