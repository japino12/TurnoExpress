# Interfaz web — primera versión

La aplicación utiliza HTML, CSS y JavaScript nativos servidos por Spring Boot en el mismo origen que la API. No requiere Node, npm ni dependencias remotas para funcionar. La ruta `/` es pública; los endpoints privados conservan sus reglas de sesión y CSRF.

## Diseño

- Paleta: verde petróleo `#165d50`, texto `#142e2c`, fondo `#f7f8f4`, borde `#dce4df`.
- Tipografía de sistema para la interfaz y Georgia para el título principal.
- Espaciado, botones, tarjetas, formularios, estados de cita y diálogos reutilizables mediante CSS.
- Diseño adaptable, navegación por teclado, enlace de salto, foco visible, mensajes de carga/error/vacío, estados textuales y movimiento reducido.
- La ilustración de calendario es un ejemplo, no datos de una cita real.

## Flujo implementado

- Explorar negocios, buscar por nombre entre los cargados, consultar servicios, profesionales y disponibilidad real.
- Registro, inicio/cierre de sesión, confirmación de citas y listado/cancelación de reservas propias.
- Mis citas separa próximas citas e historial y muestra nombres de negocio, servicio y profesional devueltos por el servidor. El selector de reserva presenta duración y precio sin recortar el nombre del servicio.
- Registrar un negocio y consultar su agenda, filtrar por fecha, profesional y estado, y actualizar estados autorizados.
- Configurar servicios, duración, precio, moneda y estado. Incorporar al propietario como profesional, asignar servicios y guardar intervalos por día de la semana. Las operaciones conservan el control del backend por membresía.

El cliente no guarda tokens en almacenamiento local; obtiene CSRF antes de cada escritura y usa la sesión del servidor. Los datos de API se insertan con `textContent`, no HTML. La política CSP limita scripts, estilos y conexiones al mismo origen. Los permisos y el precio final siguen en el backend.

## Pendientes

- Invitaciones y administración de empleados externos (la incorporación actual es únicamente la del propietario).
- Búsqueda paginada en servidor, conservación de los nombres originales de los servicios y negocios (hoy se muestran nombres actuales), gestión del empleado.
- Revisión visual en navegador y prueba de extremo a extremo con datos ficticios; auditoría de seguridad antes de publicar.

## Abrir en local

Arrancar el backend con el perfil `mysql` y las variables de conexión de la cuenta local. Abrir `http://127.0.0.1:8080/` en el navegador. Sin base de datos se puede cargar la interfaz, pero no consultar ni confirmar citas.

Las pruebas de lógica del navegador no necesitan dependencias externas: desde `backend` ejecutar `node --test src/test/frontend/panel-negocio.test.cjs` (Node 18 o superior). No son pruebas de extremo a extremo; estas requieren el navegador y MariaDB.
