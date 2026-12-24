# Autenticación (desarrollo local)

Se utiliza Spring Security con sesión HTTP, protección CSRF y una lista explícita de rutas autorizadas. No se emiten JWT ni se implementan rutas administrativas todavía.

| Método | Ruta | Acceso |
| --- | --- | --- |
| GET | `/api/auth/csrf` | Público; devuelve `headerName` y `token`. |
| POST | `/api/auth/registro` | Público con CSRF; JSON con `nombre`, `correo`, `clave`. |
| POST | `/api/auth/login` | Público con CSRF; formulario `application/x-www-form-urlencoded` con `correo`, `clave`. |
| GET | `/api/auth/me` | Sesión autenticada de cliente. |
| POST | `/api/auth/logout` | CSRF; invalida la sesión. |

El cliente debe conservar la cookie de sesión y enviar el token CSRF en su cabecera en las operaciones POST. Debe obtener un token nuevo después de iniciar o cerrar sesión. Inicio/cierre correctos devuelven 204; las credenciales incorrectas devuelven 401 sin identificar qué dato fue incorrecto. El perfil devuelve solo correo y roles, nunca el hash.

El registro normaliza el correo, exige contraseña de 15 a 128 caracteres y guarda solo un hash PBKDF2-HMAC-SHA256 con sal aleatoria (600.000 iteraciones y formato versionado). No admite la asignación de roles: todos los usuarios autenticados reciben `ROLE_CLIENTE`, y los privilegios por negocio requerirán comprobar membresías en el servidor. La restricción UNIQUE del correo impide duplicados; la respuesta 202 es igual para registro nuevo y correo existente. No se verifica todavía la propiedad del correo.

Las rutas `/admin` y `/api/admin` se deniegan incluso si una autoridad administrativa aparece en una sesión. Las rutas futuras no se habilitan automáticamente. Hay límites locales y temporales por dirección IP para registro e inicio de sesión (5 y 10 peticiones por minuto, respectivamente), y 20 intentos de inicio de sesión por cuenta normalizada. Los intentos cuentan también cuando son válidos. No sustituye un limitador distribuido y puede limitar accesos legítimos compartidos.

La aplicación escucha exclusivamente en localhost. Para producción, usar HTTPS, `SESSION_COOKIE_SECURE=true`, verificación de correo, recuperación de contraseña, un limitador distribuido, revocación de sesiones, autorización por negocio, MFA para administración, auditoría y respaldo. No usar la cuenta root de MariaDB como cuenta de aplicación.
