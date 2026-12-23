# Controles de seguridad previstos

Estos criterios son pendientes de implementación y verificación.

1. Comprobar propiedad y negocio en cada consulta o modificación, incluso si cambia el ID.
2. Impedir la asignación de privilegios desde el registro público.
3. Restringir rutas y operaciones administrativas en el servidor.
4. Mantener credenciales fuera del código.
5. Ignorar archivos .env y analizar secretos antes de publicar.
6. Obtener el precio del catálogo del negocio en el servidor.
7. Si hay pagos, verificar firma, importe, moneda y estado con el proveedor. Procesar cada evento una sola vez.
8. Si hay cupones, validar límites dentro de una transacción. Para reservas, bloquear la agenda del empleado antes de volver a verificar cruces e insertar.
9. Limitar intentos de acceso y exigir segundo factor para administración.
10. Si hay chatbot, limitar herramientas y verificar permisos por operación.
11. Renderizar perfiles como texto y definir una política de seguridad de contenido.
12. Validar y recodificar imágenes con límites de tamaño y almacenamiento sin ejecución.
13. Parametrizar consultas SQL y restringir permisos de base de datos.
14. Aislar copias de seguridad y ensayar restauraciones.
15. Auditar cambios y accesos sin secretos. Alertar si dejan de recibirse registros.
