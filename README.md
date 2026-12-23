# TurnoExpress

Plataforma de reservas para varios negocios. El primer caso de uso es una barbería.

## Primer avance

La clase [Turno](backend/src/main/java/turnoexpress/Turno.java) compara dos intervalos del mismo empleado y establecimiento. Para una cita de 10:00 a 10:30, otra a las 10:15 se cruza y una a las 10:30 puede empezar. Se asume una agenda local por empleado y negocio.

En PowerShell, desde la raíz del proyecto con JDK 17 o superior, ejecuta ` .\probar.ps1 `. Deben aparecer ocho resultados OK. Puedes configurar JAVA_HOME para elegir el JDK.

## Próximas entregas

1. Modelar negocios, personal, servicios, horarios y reservas en MySQL.
2. Exponer disponibilidad y reservas mediante Spring Boot y probar solicitudes simultáneas.
3. Diseñar y construir el flujo web de reserva con HTML, CSS y JavaScript.

El prototipo solo compara horarios en memoria. Falta implementar persistencia, autenticación e interfaz.

[Alcance y criterios de aceptación](docs/alcance.md) · [Controles previstos](docs/seguridad.md)
