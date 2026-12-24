# Modelo de datos de TurnoExpress

Esta propuesta organiza los datos necesarios para reservar citas. Servirá de base para crear las tablas en MySQL.

Cada negocio tendrá su catálogo, empleados, horarios y citas, además de una zona horaria. Un usuario podrá reservar como cliente y pertenecer a uno o varios negocios. La membresía indica su relación con cada negocio, sus roles y si está activa. El correo será único y la credencial se guardará de forma segura.

Cada empleado estará vinculado a una membresía de su negocio. Los servicios tendrán nombre, duración, precio, moneda y estado. La relación entre empleados y servicios indicará quién puede prestar cada uno, sin duplicados ni cruces entre negocios.

La agenda tendrá horarios semanales y bloqueos para ausencias, en la hora local del negocio. Los tramos deben ser válidos y no solaparse; los descansos pueden quedar como espacios libres.

Una cita relacionará al negocio, cliente, servicio y empleado. Guardará inicio y fin en UTC, estado y el precio, moneda y duración acordados. Así, los cambios del catálogo no alterarán el historial. Al cancelar, la cita se conserva y el horario queda libre.

Antes de reservar, el servidor comprobará que el servicio y el empleado estén activos, que el empleado preste ese servicio y que el horario esté disponible. El precio y la duración se tomarán del catálogo, no del cliente.

Para evitar reservas simultáneas, se bloqueará la agenda del empleado en una transacción y se comprobarán de nuevo las citas y los bloqueos antes de guardar. Los cambios de disponibilidad usarán el mismo bloqueo. Una cita puede empezar justo cuando termina otra.

Las consultas y cambios deberán respetar el negocio y los permisos del usuario. El registro público no asignará roles administrativos. Las relaciones se protegerán con claves y restricciones en MySQL; la disponibilidad y los permisos también necesitarán validación y pruebas en el servidor.