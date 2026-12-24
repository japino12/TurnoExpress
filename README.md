# TurnoExpress

Aplicación web de reservas para pequeños negocios. Permite consultar servicios, profesionales y horarios disponibles, reservar una cita y gestionar la agenda del establecimiento desde un solo lugar. El primer caso de uso es una barbería, pero el modelo admite varios negocios.

**Estado:** MVP funcional en desarrollo local. No hay un despliegue público todavía.

## Funcionalidades

| Cliente | Propietario del negocio |
| --- | --- |
| Explorar negocios y servicios | Registrar establecimientos propios |
| Registrarse e iniciar sesión | Crear y editar servicios y precios |
| Elegir profesional, fecha y horario | Incorporarse como profesional y asignarse servicios |
| Reservar y cancelar citas propias | Configurar horarios semanales |
| Consultar próximas citas e historial | Filtrar la agenda y actualizar estados de citas |

El servidor calcula la disponibilidad según la duración del servicio, la jornada y las ocupaciones; valida el precio en el catálogo y vuelve a comprobar la disponibilidad dentro de una transacción al reservar.

## Tecnologías

- Java 25, Spring Boot 3.5.16 y Maven.
- Spring Security, API REST y persistencia JDBC con MySQL Connector/J (perfil Maven `mysql`).
- MariaDB 10.4.32, ejecutada localmente con XAMPP; esquema SQL relacional.
- HTML, CSS y JavaScript nativos, servidos por Spring Boot.
- JUnit, pruebas de integración opcionales con MariaDB y pruebas de JavaScript con Node.js.

## Arquitectura

```mermaid
flowchart LR
    A[Navegador HTML CSS JS] -->|HTTP / JSON| B[API Spring Boot]
    B --> C[Autenticación y autorización]
    C --> D[Reglas de negocio]
    D --> E[Acceso a datos JDBC]
    E --> F[(MariaDB)]
```

La aplicación combina la arquitectura cliente-servidor con separación de responsabilidades. El cliente no accede directamente a la base de datos; las reglas de disponibilidad, autorización y precios permanecen en el servidor.

## Organización del repositorio

```text
TurnoExpress/
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/java/turnoexpress/
│       ├── main/resources/
│       └── test/
├── docs/
├── schema.sql
├── probar.ps1
└── README.md
```

## Ejecutar en local

Requisitos: JDK 25, Maven 3.9 o superior y MariaDB/MySQL compatible. Node.js es opcional para las pruebas de JavaScript.

1. Clona el repositorio y abre su carpeta en tu IDE.
2. Inicia MariaDB (en XAMPP, el módulo **MySQL**). Desde una conexión administrativa crea una base vacía:

   ```sql
   CREATE DATABASE turnoexpress CHARACTER SET utf8mb4;
   ```

3. Ejecuta [schema.sql](schema.sql) únicamente en esa base vacía. No es un script de migración ni se debe volver a ejecutar sobre una base existente.
4. Crea una cuenta de aplicación con permisos limitados siguiendo [la guía de MariaDB](docs/mariadb-cuenta-aplicacion.md). No utilices `root` para ejecutar la aplicación.
5. En PowerShell, desde la raíz del repositorio:

   ```powershell
   cd backend
   $env:DB_URL='jdbc:mysql://127.0.0.1:3306/turnoexpress'
   $env:DB_USER='turnoexpress_app'
   $env:DB_PASSWORD=[System.Net.NetworkCredential]::new('',(Read-Host 'Clave de MariaDB' -AsSecureString)).Password
   mvn -Pmysql spring-boot:run
   ```

6. Abre http://127.0.0.1:8080/ y comprueba la conexión en http://127.0.0.1:8080/api/estado/base-datos.

Registra cuentas ficticias, crea un negocio y configura un profesional con servicios y horarios para ensayar el flujo completo. Detén el servidor con Ctrl+C y elimina la variable de esta sesión con `Remove-Item Env:DB_PASSWORD`.

## Pruebas

Desde `backend`:

```powershell
mvn -Pmysql verify
node --test src/test/frontend/panel-negocio.test.cjs
```

Las pruebas opcionales con MariaDB requieren las variables `TE_TEST_DB_URL`, `TE_TEST_DB_USER` y, si corresponde, `TE_TEST_DB_PASSWORD`. Usa un entorno aislado y una cuenta de pruebas distinta de la de ejecución. La prueba concurrente requiere habilitación explícita (`TE_TEST_CONCURRENCY=1`) y permiso para crear y eliminar su esquema temporal aleatorio. Nunca realices estas pruebas con credenciales o datos de producción.

Validaciones locales realizadas durante el desarrollo:

- Pruebas Java: 64 detectadas, 61 satisfactorias y 3 de integración opcional omitidas en la última compilación general.
- Dos pruebas de integración de catálogo y agenda ejecutadas satisfactoriamente contra MariaDB real en una ejecución anterior.
- Cuatro pruebas de JavaScript satisfactorias.
- Flujo manual de registro, configuración de negocio, reserva y cancelación, con comprobación de disponibilidad, incluida la creación y cancelación con la cuenta de permisos limitados.
- Ensayo de restauración de una copia SQL en un esquema independiente; se compararon los recuentos de usuarios, negocios, servicios y citas.

## Seguridad

El MVP incorpora autenticación mediante sesión, protección CSRF, políticas de contenido CSP, limitación de intentos de autenticación, autorización por membresía, consultas parametrizadas y validación de reservas y precios en el servidor. También registra eventos de seguridad sin guardar contraseñas o cuerpos de solicitudes. No se incluyen credenciales, archivos de respaldo ni logs en el repositorio.

Esto no equivale a una auditoría de seguridad completa. Antes de un despliegue real se necesitan HTTPS, gestión segura de secretos, verificación de permisos efectivos, alertas independientes y respaldos cifrados y aislados. Consulta la [matriz de riesgos](docs/seguridad.md).

## Documentación

- [Alcance y criterios de aceptación](docs/alcance.md)
- [Modelo de datos](docs/modelo-datos.md)
- [Interfaz web](docs/frontend.md)
- API: [autenticación](docs/api-auth.md), [catálogo](docs/api-catalogo.md), [equipo](docs/api-equipo.md), [disponibilidad](docs/api-disponibilidad.md), [reservas](docs/api-reservas.md) y [gestión de citas](docs/api-gestion-citas.md).
- [Cuenta de aplicación MariaDB](docs/mariadb-cuenta-aplicacion.md)
- [Respaldo y restauración](docs/respaldo-restauracion.md)
- [Controles de seguridad](docs/seguridad.md)

## Próximos pasos

- Invitación de otros profesionales, recuperación de contraseña y verificación de correo.
- Mejoras de accesibilidad y pruebas de interfaz en diferentes dispositivos.
- Consolidar pruebas con MariaDB, monitoreo y automatización de respaldos.
- Preparar un despliegue de demostración con base de datos administrada.

No incluye pagos, cupones, carga de archivos ni chatbot en esta versión.
