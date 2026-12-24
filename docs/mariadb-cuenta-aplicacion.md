# Cuenta de aplicación en MariaDB

Preparación para XAMPP local, con el esquema `turnoexpress` existente. La cuenta de aplicación no sustituye ni modifica la cuenta administrativa. Ejecutar la creación y permisos desde una conexión administrativa, no desde Spring Boot. No guardar contraseñas en este archivo ni en scripts versionados.

## Permisos de runtime

Crear una cuenta nueva `turnoexpress_app` limitada al host `127.0.0.1`, con una contraseña aleatoria propia (distinta de la cuenta de demostración web). Si el nombre ya existe, detenerse y verificar sus privilegios; no reutilizar una cuenta desconocida.

Después de crearla, aplicar estas autorizaciones de tabla:

```sql
GRANT SELECT, INSERT ON turnoexpress.usuario TO 'turnoexpress_app'@'127.0.0.1';
GRANT SELECT, INSERT ON turnoexpress.negocio TO 'turnoexpress_app'@'127.0.0.1';
GRANT SELECT, INSERT ON turnoexpress.membresia TO 'turnoexpress_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON turnoexpress.rol TO 'turnoexpress_app'@'127.0.0.1';
GRANT SELECT, INSERT ON turnoexpress.membresia_rol TO 'turnoexpress_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON turnoexpress.empleado TO 'turnoexpress_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON turnoexpress.servicio TO 'turnoexpress_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON turnoexpress.empleado_servicio TO 'turnoexpress_app'@'127.0.0.1';
GRANT SELECT, INSERT, DELETE ON turnoexpress.horario_semanal TO 'turnoexpress_app'@'127.0.0.1';
GRANT SELECT ON turnoexpress.bloqueo TO 'turnoexpress_app'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE ON turnoexpress.cita TO 'turnoexpress_app'@'127.0.0.1';
SHOW GRANTS FOR 'turnoexpress_app'@'127.0.0.1';
```

Los permisos se derivan de las consultas del MVP. No conceder CREATE, ALTER, DROP, GRANT OPTION ni permisos globales. Se permite DELETE solo en `horario_semanal`; las citas canceladas se conservan. Las cláusulas de upsert de rol, empleado y empleado_servicio necesitan UPDATE. Se deben verificar los bloqueos `FOR UPDATE` en la versión de MariaDB instalada; evitar ampliar permisos indiscriminadamente.

## Configuración de Spring Boot

En PowerShell, desde `backend`, detener previamente cualquier servidor y configurar `DB_URL`, `DB_USER` y `DB_PASSWORD` para esta sesión. Ingresar la contraseña de manera interactiva, no en el comando:

```powershell
$env:DB_URL='jdbc:mysql://127.0.0.1:3306/turnoexpress'
$env:DB_USER='turnoexpress_app'
$env:DB_PASSWORD=[System.Net.NetworkCredential]::new('',(Read-Host 'Clave de MariaDB' -AsSecureString)).Password
mvn -Pmysql spring-boot:run
```

Al finalizar, detener Spring Boot y quitar el valor de la sesión con `Remove-Item Env:DB_PASSWORD`. No guardar el valor en el repositorio, captura, correo o chat. Las variables de entorno son apropiadas para desarrollo local; producción requiere un almacén de secretos y HTTPS.

Verificar `/api/estado/base-datos`, luego inicio de sesión, consulta de catálogo, disponibilidad y una reserva ficticia. Las pruebas de integración que crean tablas temporales y esquemas exigen una cuenta **distinta** de la de runtime y un entorno de prueba; no ampliar los permisos de la cuenta de runtime para ejecutarlas.

Estado: cuenta de runtime creada y conectada; se comprobaron lectura del catálogo y citas, creación y cancelación de una cita ficticia desde la interfaz. La cuenta root permanece separada. Falta verificar las demás operaciones de configuración con la cuenta restringida, revisar los privilegios efectivos y rotar credenciales si se expusieron en el historial del cliente SQL.
