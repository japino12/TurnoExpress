# API de negocios y servicios

## Rutas públicas

| Método | Ruta | Resultado |
| --- | --- | --- |
| GET | `/api/negocios` | Negocios activos, sin información privada. |
| GET | `/api/negocios/{negocioId}/servicios` | Servicios activos del negocio activo. |

## Rutas privadas

Usan la sesión del cliente y un token CSRF para POST y PUT. La identidad se obtiene de la sesión, nunca del cuerpo de la solicitud. Las operaciones sobre un negocio verifican que la cuenta, la membresía y el negocio estén activos y que la membresía tenga el rol `PROPIETARIO`. El rol no es global. Las rutas administrativas se mantienen deshabilitadas.

| Método | Ruta | Resultado |
| --- | --- | --- |
| GET | `/api/mis-negocios` | Negocios que el usuario posee. |
| POST | `/api/mis-negocios` | Crea negocio y membresía de propietario en una transacción. |
| GET | `/api/mis-negocios/{negocioId}/servicios` | Catálogo del propietario, incluidos servicios inactivos. |
| POST | `/api/mis-negocios/{negocioId}/servicios` | Crea un servicio activo. |
| PUT | `/api/mis-negocios/{negocioId}/servicios/{servicioId}` | Actualiza un servicio del propio negocio; permite desactivarlo sin borrar historial. |

Todos los listados tienen un máximo de 50 registros. Para obtener otra página, enviar `?despuesDe=ID` con el último ID recibido (paginación por cursor). Una lista vacía es válida.

Ejemplo de nuevo negocio:

```json
{"nombre":"Barbería de prueba","zonaHoraria":"America/Bogota"}
```

Ejemplo de nuevo servicio:

```json
{"nombre":"Corte","duracionMinutos":30,"precio":25000.00,"moneda":"COP"}
```

Para editar incluir también `activo` (booleano). Nombre de hasta 150 caracteres, duración entre 1 y 720 minutos, tarifa no negativa y máximo 99.999.999,99, con precisión según la moneda (hasta dos decimales). Campos de identidad adicionales no se usan. La duración y el precio que se guarden en una futura reserva deberán obtenerse de este catálogo en el servidor.

Creación correcta: 201; consulta o edición: 200; datos inválidos: 400; autenticación requerida: 401; CSRF inválido: 403; recurso privado inexistente o ajeno: 404 indistinguible; problema de base de datos: 503 genérico. Las escrituras son transaccionales y las consultas SQL están parametrizadas. No se borran servicios físicamente.

Pendiente: invitaciones y membresías de empleados, asignación de servicios a empleados, horarios, límites de creación de negocios, revocación de permisos, auditoría y reservas con control de concurrencia. El registro actual no verifica el correo: no habilitar la plataforma en producción hasta añadir ese control.
