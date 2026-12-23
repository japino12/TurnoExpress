# Alcance inicial

El visitante consulta negocios y servicios. El cliente elige servicio, profesional y hora, confirma y consulta o cancela sus propias citas. El empleado ve su agenda. El propietario gestiona el catálogo, el personal y los horarios de su negocio. El administrador gestiona la plataforma.

## Primera reserva

Como cliente quiero elegir una hora disponible para recibir el servicio sin esperar un turno presencial.

- Mostrar solo intervalos en los que cabe el servicio completo, respetando descansos y horario laboral.
- Calcular duración y precio en el servidor según el servicio y verificar que el empleado esté habilitado.
- Ante dos solicitudes concurrentes para el mismo empleado y horario, confirmar una sola y ofrecer alternativas a la otra.
- Al cancelar, liberar el intervalo y conservar el historial.
- Mostrar fecha, hora, establecimiento, empleado y precio antes de confirmar.

## Diseño pendiente

Preparar en Figma el recorrido desde la búsqueda hasta la confirmación. Incluir estados de carga, agenda vacía, error y horario recién ocupado. Revisar navegación por teclado, contraste y versión móvil. Documentar componentes, estados y movimiento reducido antes del desarrollo web.
