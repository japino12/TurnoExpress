# API de profesionales y horarios

Primera versión para establecimientos atendidos por su propio propietario. No se crea una cuenta de otra persona, ni se vincula a una persona sin aceptación. Las invitaciones a empleados externos quedan pendientes.

## Rutas privadas

Requieren sesión y, para POST/PUT, token CSRF. Cada operación comprueba la membresía activa de propietario en el negocio de la URL; para asignaciones y horarios también verifica el empleado y el servicio del mismo negocio.

| Método | Ruta | Operación |
| --- | --- | --- |
| POST | `/api/mis-negocios/{negocioId}/empleados/yo` | Incorporar al propietario autenticado como profesional; repetir no crea duplicados. |
| GET | `/api/mis-negocios/{negocioId}/empleados` | Listar el equipo. |
| GET | `/api/mis-negocios/{negocioId}/empleados/{empleadoId}/servicios` | Listar asignaciones. |
| PUT | `/api/mis-negocios/{negocioId}/empleados/{empleadoId}/servicios/{servicioId}` | Activar o desactivar una asignación. |
| GET | `/api/mis-negocios/{negocioId}/empleados/{empleadoId}/horarios` | Consultar jornada semanal. |
| PUT | `/api/mis-negocios/{negocioId}/empleados/{empleadoId}/horarios/{dia}` | Reemplazar los tramos de un día en una transacción. |

El cuerpo de una asignación es `{"activo":true}` o `{"activo":false}`. Los listados de empleados y asignaciones usan cursor `despuesDe` y un máximo de 50 elementos.

Ejemplo de jornada (1 = lunes, 7 = domingo; horas locales del negocio, sin segundos; máximo 10 tramos por día):

```json
{"tramos":[{"inicio":"09:00","fin":"12:00"},{"inicio":"13:00","fin":"17:00"}]}
```

No se admiten tramos invertidos, solapados ni que crucen medianoche. Se admiten tramos consecutivos y una lista vacía representa un día sin atención. La primera versión rechaza el cambio de cualquier día si el empleado tiene una cita futura o en curso no cancelada; retirar una asignación se rechaza si hay una cita futura o en curso de ese servicio. Devuelve 409 para esos conflictos. Las citas no se modifican ni eliminan al editar una jornada.

## Ruta pública

`GET /api/negocios/{negocioId}/servicios/{servicioId}/empleados?despuesDe=0` devuelve profesionales activos vinculados a un servicio activo del negocio; únicamente identificador, nombre de perfil y estado. Al incorporarse, el propietario usa su propio nombre como nombre público profesional. No se publican correos ni detalles de cuentas. La disponibilidad omite ahora también a usuarios desactivados.

Las escrituras de la jornada y asignaciones bloquean el registro del empleado y verifican los permisos dentro de la misma transacción. El futuro módulo de reservas deberá tomar ese mismo bloqueo antes de comprobar disponibilidad y guardar. Aún faltan invitaciones aceptadas por terceros, gestión de ausencias, revocación de membresías y pruebas concurrentes contra tablas InnoDB permanentes aisladas.
