# Respaldo y recuperación local de TurnoExpress

El respaldo contiene datos y hashes de contraseñas. Mantenerlo fuera del repositorio, no compartirlo ni subirlo a GitHub. Un archivo en el mismo equipo no protege por sí solo contra ransomware o fallo del disco.

## Exportación en XAMPP (Windows)

Con MariaDB encendido, usar una cuenta administrativa exclusivamente para la exportación. No ampliar privilegios de `turnoexpress_app` para respaldos.

```powershell
$carpeta=Join-Path $HOME 'Documents\TurnoExpress-backups'
New-Item -ItemType Directory -Path $carpeta -Force | Out-Null
$archivo=Join-Path $carpeta ('turnoexpress-' + (Get-Date -Format 'yyyyMMdd-HHmmss') + '.sql')
& 'C:\xampp\mysql\bin\mysqldump.exe' -h 127.0.0.1 -u root -p --single-transaction --skip-lock-tables --quick --skip-add-drop-table "--result-file=$archivo" turnoexpress
if($LASTEXITCODE -eq 0){Get-Item -LiteralPath $archivo | Select-Object Name,Length,LastWriteTime}else{Write-Warning 'La exportación falló. No usar ese archivo como respaldo.'}
```

No incluir la opción `--databases`: el volcado de un esquema individual debe poder importarse en un esquema vacío de prueba sin una orden `USE turnoexpress`. `--skip-add-drop-table` evita instrucciones de eliminación de tablas al restaurar. Verificar el archivo antes de usarlo. No compartir su contenido.

## Plan de prueba de restauración

1. Confirmar que el proceso de exportación terminó correctamente, el archivo existe y tiene contenido.
2. Crear un esquema nuevo con nombre único, diferente de `turnoexpress`, usando una cuenta administrativa.
3. Inspeccionar las instrucciones estructurales del respaldo, sin mostrar los datos: confirmar que no contiene instrucciones que cambien de esquema ni eliminen bases o tablas.
4. Importar exclusivamente en ese esquema de prueba. Comprobar tablas, restricciones y cantidades de registros; no apuntar el backend a la base real durante la prueba.
5. Documentar el resultado. No eliminar el esquema de prueba sin autorización.

## Resultado del primer ensayo local

El respaldo independiente de Git (13.728 bytes) contenía instrucciones de creación de las 11 tablas; no se detectaron órdenes de cambio de esquema ni eliminación de tablas. Se importó sin errores visibles en `turnoexpress_restore_test`. La consulta de recuentos devolvió 2 usuarios, 1 negocio, 3 servicios y 3 citas tanto en el original como en el esquema restaurado. Es una comprobación inicial de recuperación; falta comparar las otras tablas, restricciones e integridad completa. No se eliminó el esquema de prueba.

Para producción, establecer respaldos cifrados, con acceso restringido y al menos una copia aislada del servidor; ensayar periódicamente la recuperación y documentar retención y tiempo de restauración.
