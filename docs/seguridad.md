# Auditoría de seguridad de TurnoExpress — MVP local

Alcance: código, configuración, pruebas automatizadas y flujo de reserva probado en el navegador. No es una certificación ni una prueba de penetración de un servidor público.

| # | Riesgo original | Resultado del examen | Acción pendiente |
|---|---|---|---|
| 1 | ID ajeno en URL | Consultas y escrituras privadas usan la identidad de sesión, membresía de propietario y negocio; citas propias filtradas por cliente. Pruebas de recursos ajenos. | Repetir integración MariaDB y añadir pruebas por cada futura ruta. |
| 2 | Registro como admin | El registro ignora privilegios del cuerpo; todas las cuentas son ROLE_CLIENTE. | Verificar correo; no habilitar creación pública de administradores. |
| 3 | Entrar a /admin | Administración y API administrativa denegadas por defecto, incluso para roles simulados. | Si se implementa, autorización explícita, MFA y auditoría. |
| 4 | API key en código | No hay proveedor de API integrado. Credenciales JDBC via variables de entorno. Escaneo orientativo de archivos candidatos a Git sin coincidencias. | Escáner de secretos en CI y gestión de secretos de despliegue. |
| 5 | .env en Git | Archivos .env, claves, logs y backups ignorados; comprobada exclusión. | Revisar todo el historial antes de publicación; nunca subir datos reales. |
| 6 | Editar precio | El servidor lee precio, moneda y duración del catálogo bajo bloqueo. La solicitud de reserva no tiene campo de precio. | Mantener validación si se añaden pagos o descuentos. |
| 7 | Webhook falso | No aplicable: no hay pagos ni webhooks. | Si se implementan, verificar firma, importes y eventos duplicados. |
| 8 | Cupón repetido | No hay cupones. Para reservas, prueba concurrente previa confirmó una sola cita con dos conexiones. | Límites transaccionales si se añaden cupones; repetir concurrencia antes del despliegue. |
| 9 | Fuerza bruta | Límites locales por IP y cuenta normalizada (20 accesos por cuenta/minuto); tamaño de credenciales acotado. PBKDF2 con sal y memoria del limitador acotada. | Limitador compartido, proxies confiables, recuperación y verificación de correo; MFA administrativa futura. |
| 10 | Inyección al chatbot | No aplicable: no hay chatbot. | No conectar herramientas sin autorización y límites por operación. |
| 11 | Script en perfil | Contenido dinámico por textContent, CSP restrictiva, CSS y JS locales. | Prueba de extremo a extremo de contenidos y CSP; revisar componentes nuevos. |
| 12 | Web shell en foto | No aplicable: no hay subida de archivos. | Si se añade, límites, validación, recodificación y almacenamiento no ejecutable. |
| 13 | Inyección SQL | Consultas parametrizadas; fragmentos estructurales controlados por el código. | Cuenta de aplicación limitada por tabla, validada para conexión, consultas, reserva y cancelación. Revisar permisos efectivos y comprobar las demás operaciones; escaneo y pruebas adicionales. |
| 14 | Ransomware | Copia local y restauración en esquema independiente ensayadas; recuentos de cuatro tablas comparados. | Copias cifradas y aisladas, automatización, protección del servidor y acceso mínimo. |
| 15 | Semanas sin logs | Eventos HTTP sensibles con resultado, sin cuerpo, credenciales o correo. Logs locales rotados, historia máxima 30 días, límite global 200 MB. | Retención comprobada, identidad interna del actor, protección contra modificaciones, envío independiente y alerta por ausencia de registros. |

## Controles previos a despliegue

- El servicio escucha en localhost. Configurar HTTPS y cookie Secure para producción. El proxy debe preservar una IP confiable sin aceptar cabeceras arbitrarias.
- Usar una cuenta de MariaDB dedicada, sin permisos DDL, administración, GRANT ni acceso a otros esquemas. El administrador crea el esquema y cuenta por separado. La cuenta de runtime necesita SELECT/INSERT/UPDATE de los datos usados por la aplicación, DELETE de horario_semanal para reemplazar tramos; revisar y acotar permisos por tabla. Las pruebas que crean esquemas deben usar credenciales independientes y un entorno aislado. No se han modificado usuarios ni permisos de MariaDB.
- Mantener contraseñas con el mecanismo de secretos del entorno, no en Git. No usar contraseñas de demostración en producción. No exponer MariaDB al navegador.
- Guardar copias fuera del servidor y repositorio, restringir su acceso y ensayar una restauración en un esquema aislado. Todavía no se ha realizado la copia/restauración.
- logs/turnoexpress.log registra eventos de autenticación, perfil, administración y operaciones privadas. El filtro no registra correos, contraseñas, tokens, cabeceras ni cuerpos. Hay rotación por tamaño y antigüedad; los límites de espacio pueden reducir la retención. Los registros locales no sustituyen auditoría inmutable ni alertas automáticas de silencio.
- Ejecutar pruebas locales, integración aislada y pruebas de navegador; revisar dependencias y secretos en CI antes de publicar. No se ha realizado escaneo de dependencias ni auditoría externa.

## Referencias de diseño defensivo

- [OWASP Authorization Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Authorization_Cheat_Sheet.html)
- [OWASP SQL Injection Prevention Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/SQL_Injection_Prevention_Cheat_Sheet.html)
