package turnoexpress;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.*;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class DatosAgendaMariaDBTest {
    @Test
    void consultasEnMariaDBConTablasTemporales() throws Exception {
        String url = System.getenv("TE_TEST_DB_URL");
        String user = System.getenv("TE_TEST_DB_USER");
        assumeTrue(url != null && user != null, "Prueba de MariaDB no configurada");
        try (Connection c = DriverManager.getConnection(url, user,
                System.getenv().getOrDefault("TE_TEST_DB_PASSWORD", "")); Statement s = c.createStatement()) {
            for (String tabla : List.of("usuario", "negocio", "membresia", "empleado", "servicio", "empleado_servicio",
                    "horario_semanal", "bloqueo", "cita")) {
                s.executeUpdate("CREATE TEMPORARY TABLE te_tmp_" + tabla + " LIKE " + tabla);
                s.executeUpdate("ALTER TABLE te_tmp_" + tabla + " RENAME TO " + tabla);

            }
            s.executeUpdate("INSERT INTO usuario (id,nombre,correo,clave_hash) VALUES (1,'Prueba','agenda@example.test','ficticio')");
            s.executeUpdate("INSERT INTO negocio (id,nombre,zona_horaria) VALUES (1,'Prueba','America/Bogota')");
            s.executeUpdate("INSERT INTO membresia (id,negocio_id,usuario_id) VALUES (1,1,1)");
            s.executeUpdate("INSERT INTO empleado (id,negocio_id,membresia_id) VALUES (1,1,1)");
            s.executeUpdate(
                    "INSERT INTO servicio (id,negocio_id,nombre,duracion_minutos,precio,moneda) VALUES (1,1,'Servicio',60,0,'COP')");
            s.executeUpdate("INSERT INTO empleado_servicio (empleado_id,servicio_id,negocio_id) VALUES (1,1,1)");
            s.executeUpdate(
                    "INSERT INTO horario_semanal (negocio_id,empleado_id,dia_semana,hora_inicio,hora_fin) VALUES (1,1,1,'09:00','12:00')");
            s.executeUpdate(
                    "INSERT INTO bloqueo (negocio_id,empleado_id,inicio_utc,fin_utc) VALUES (1,1,'2026-12-21 14:30:00','2026-12-21 15:00:00')");
            s.executeUpdate(
                    "INSERT INTO cita (negocio_id,cliente_id,empleado_id,servicio_id,inicio_utc,fin_utc,estado,precio,moneda,duracion_minutos) VALUES (1,1,1,1,'2026-12-21 15:00:00','2026-12-21 16:00:00','confirmada',0,'COP',60)");
            s.executeUpdate(
                    "INSERT INTO cita (negocio_id,cliente_id,empleado_id,servicio_id,inicio_utc,fin_utc,estado,precio,moneda,duracion_minutos) VALUES (1,1,1,1,'2026-12-21 16:00:00','2026-12-21 17:00:00','cancelada',0,'COP',60)");
            s.executeUpdate(
                    "INSERT INTO bloqueo (negocio_id,empleado_id,inicio_utc,fin_utc) VALUES (2,1,'2026-12-21 16:00:00','2026-12-21 17:00:00')");
            LocalDate fecha = LocalDate.of(2026, 12, 21);
            assertEquals(List.of(LocalDateTime.of(2026, 12, 21, 16, 0)), DatosAgenda.calcular(c, 1, 1, 1, fecha, 30));
            assertThrows(IllegalArgumentException.class, () -> DatosAgenda.calcular(c, 2, 1, 1, fecha, 30));
            s.executeUpdate("UPDATE empleado_servicio SET activo=0 WHERE empleado_id=1 AND servicio_id=1");
            assertThrows(IllegalArgumentException.class, () -> DatosAgenda.calcular(c, 1, 1, 1, fecha, 30));
            s.executeUpdate("UPDATE empleado_servicio SET activo=1 WHERE empleado_id=1 AND servicio_id=1");
            javax.sql.DataSource fuente = org.mockito.Mockito.mock(javax.sql.DataSource.class);
            org.mockito.Mockito.when(fuente.getConnection()).thenReturn(c);
            assertEquals(List.of(LocalDateTime.of(2026, 12, 21, 16, 0)), new DatosAgenda(fuente).calcular(1, 1, 1, fecha, 30));

        }
    }
}