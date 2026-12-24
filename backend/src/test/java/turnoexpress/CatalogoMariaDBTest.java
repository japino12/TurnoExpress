package turnoexpress;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.*;
import static org.mockito.Mockito.*;
import static org.mockito.AdditionalAnswers.delegatesTo;

class CatalogoMariaDBTest {
    @Test @SuppressWarnings("unchecked")
    void propietariosAisladosYCatalogoPublicoConTablasTemporales() throws Exception {
        String url=System.getenv("TE_TEST_DB_URL"), user=System.getenv("TE_TEST_DB_USER");
        assumeTrue(url!=null && user!=null,"Prueba MariaDB no configurada");
        try(Connection c=DriverManager.getConnection(url,user,System.getenv().getOrDefault("TE_TEST_DB_PASSWORD","")); Statement s=c.createStatement()) {
            for(String tabla:List.of("usuario","negocio","membresia","rol","membresia_rol","servicio","empleado","empleado_servicio","horario_semanal","bloqueo","cita")) {
                s.executeUpdate("CREATE TEMPORARY TABLE te_test_catalogo_"+tabla+" LIKE "+tabla);
                s.executeUpdate("ALTER TABLE te_test_catalogo_"+tabla+" RENAME TO "+tabla);
            }
            s.executeUpdate("INSERT INTO usuario (nombre,correo,clave_hash) VALUES ('Prueba A','a@example.test','ficticio'),('Prueba B','b@example.test','ficticio')");
            ObjectProvider<DataSource> fuentes=mock(ObjectProvider.class);
            DataSource fuente=mock(DataSource.class);
            Connection compartida=mock(Connection.class,delegatesTo(c));
            doNothing().when(compartida).close();
            when(fuentes.getIfAvailable()).thenReturn(fuente); when(fuente.getConnection()).thenReturn(compartida);
            var catalogo=new Catalogo(fuentes);
            var a=catalogo.crearNegocio("a@example.test","Negocio A","America/Bogota");
            var b=catalogo.crearNegocio("b@example.test","Negocio B","America/Bogota");
            var d=new Catalogo.DatosServicio("Corte",30,new BigDecimal("25000.00"),"COP",true);
            var servicio=catalogo.crearServicio("a@example.test",a.id(),d);
            assertEquals(List.of(a),catalogo.misNegocios("a@example.test",0));
            assertEquals(2,catalogo.negociosPublicos(0).size());
            assertEquals(List.of(servicio),catalogo.serviciosPublicos(a.id(),0));
            assertThrows(Catalogo.NoDisponible.class,()->catalogo.crearServicio("b@example.test",a.id(),d));
            assertThrows(Catalogo.NoDisponible.class,()->catalogo.modificarServicio("b@example.test",b.id(),servicio.id(),d));
            assertThrows(Catalogo.NoDisponible.class,()->catalogo.misServicios("b@example.test",a.id(),0));
            var baja=new Catalogo.DatosServicio("Corte",30,new BigDecimal("26000.00"),"COP",false);
            var modificado=catalogo.modificarServicio("a@example.test",a.id(),servicio.id(),baja);
            assertTrue(catalogo.serviciosPublicos(a.id(),0).isEmpty());
            assertEquals(List.of(modificado),catalogo.misServicios("a@example.test",a.id(),0));
            var equipo=new Equipo(catalogo);
            var empleado=equipo.incorporarme("a@example.test",a.id());
            assertEquals(empleado,equipo.incorporarme("a@example.test",a.id()));
            var activo=catalogo.crearServicio("a@example.test",a.id(),d);
            var ajeno=catalogo.crearServicio("b@example.test",b.id(),d);
            assertThrows(Catalogo.NoDisponible.class,()->equipo.asignar("a@example.test",a.id(),empleado.id(),ajeno.id(),true));
            assertThrows(Catalogo.NoDisponible.class,()->equipo.asignar("b@example.test",a.id(),empleado.id(),activo.id(),true));
            equipo.asignar("a@example.test",a.id(),empleado.id(),activo.id(),true);
            assertEquals(List.of(empleado),equipo.publicos(a.id(),activo.id(),0));
            var tramos=List.of(new Equipo.Tramo(LocalTime.of(9,0),LocalTime.of(10,0)));
            equipo.reemplazarHorario("a@example.test",a.id(),empleado.id(),1,tramos);
            assertEquals(List.of(LocalDateTime.of(2026,12,28,14,0),LocalDateTime.of(2026,12,28,14,30)),
                    DatosAgenda.calcular(c,a.id(),empleado.id(),activo.id(),LocalDate.of(2026,12,28),30));
            c.commit();
            var reservas=new Reservas(catalogo,Clock.fixed(Instant.parse("2026-12-23T15:00:00Z"),ZoneOffset.UTC));
            var hora=Instant.parse("2026-12-28T14:00:00Z");
            var reserva= reservas.crear("b@example.test",a.id(),empleado.id(),activo.id(),hora);
            assertEquals(new BigDecimal("25000.00"),reserva.precio());
            assertThrows(Reservas.Conflicto.class,()->reservas.crear("a@example.test",a.id(),empleado.id(),activo.id(),hora));
            assertThrows(Catalogo.NoDisponible.class,()->reservas.cancelar("a@example.test",reserva.id()));
            assertEquals(List.of(reserva),reservas.listar("b@example.test",0));
            var detalle=reservas.listarDetalle("b@example.test",0).getFirst();
            assertEquals(reserva,detalle.cita());assertEquals("Negocio A",detalle.negocio());assertEquals("Corte",detalle.servicio());assertEquals("Prueba A",detalle.profesional());assertEquals("America/Bogota",detalle.zonaHoraria());
            assertTrue(reservas.listarDetalle("a@example.test",0).isEmpty());
            assertEquals("cancelada",reservas.cancelar("b@example.test",reserva.id()).estado());
            assertEquals("cancelada",reservas.cancelar("b@example.test",reserva.id()).estado());
            var segunda=reservas.crear("a@example.test",a.id(),empleado.id(),activo.id(),hora);
            assertNotEquals(reserva.id(),segunda.id());
            var gestion=new GestionCitas(catalogo,Clock.fixed(Instant.parse("2026-12-28T02:00:00Z"),ZoneOffset.UTC));
            var fecha=LocalDate.of(2026,12,28);
            assertEquals(LocalDate.of(2026,12,27),gestion.listar("a@example.test",a.id(),null,null,null,null,0).desde());
            var pagina=gestion.listar("a@example.test",a.id(),fecha,null,empleado.id(),GestionCitas.Estado.confirmada,0);
            assertEquals(1,pagina.citas().size()); assertEquals(segunda,pagina.citas().getFirst().cita());
            assertEquals("Prueba A",pagina.citas().getFirst().cliente());
            assertEquals("Corte",pagina.citas().getFirst().servicio());
            assertTrue(gestion.listar("a@example.test",a.id(),fecha,null,null,GestionCitas.Estado.confirmada,segunda.id()).citas().isEmpty());
            assertThrows(Catalogo.NoDisponible.class,()->gestion.listar("b@example.test",a.id(),fecha,null,null,null,0));
            assertThrows(Catalogo.NoDisponible.class,()->gestion.cambiar("b@example.test",b.id(),segunda.id(),GestionCitas.Estado.cancelada));
            assertThrows(Reservas.Conflicto.class,()->gestion.cambiar("a@example.test",a.id(),segunda.id(),GestionCitas.Estado.completada));
            assertEquals("cancelada",gestion.cambiar("a@example.test",a.id(),segunda.id(),GestionCitas.Estado.cancelada).cita().estado());
            assertEquals("cancelada",gestion.cambiar("a@example.test",a.id(),segunda.id(),GestionCitas.Estado.cancelada).cita().estado());
            var tercera=reservas.crear("b@example.test",a.id(),empleado.id(),activo.id(),hora);
            var cuarta=reservas.crear("b@example.test",a.id(),empleado.id(),activo.id(),hora.plusSeconds(1800));
            var posterior=new GestionCitas(catalogo,Clock.fixed(hora.plusSeconds(3600),ZoneOffset.UTC));
            assertEquals("completada",posterior.cambiar("a@example.test",a.id(),tercera.id(),GestionCitas.Estado.completada).cita().estado());
            assertEquals("inasistencia",posterior.cambiar("a@example.test",a.id(),cuarta.id(),GestionCitas.Estado.inasistencia).cita().estado());
            assertThrows(Reservas.Conflicto.class,()->posterior.cambiar("a@example.test",a.id(),tercera.id(),GestionCitas.Estado.inasistencia));
            assertEquals("completada",reservas.listar("b@example.test",tercera.id()-1).getFirst().estado());
            try(var p=c.prepareStatement("INSERT INTO cita (negocio_id,cliente_id,empleado_id,servicio_id,inicio_utc,fin_utc,estado,precio,moneda,duracion_minutos) SELECT ?,id,?,?,UTC_TIMESTAMP()+INTERVAL 1 DAY,UTC_TIMESTAMP()+INTERVAL 25 HOUR,'confirmada',25000,'COP',30 FROM usuario WHERE correo='a@example.test'")) {
                p.setLong(1,a.id()); p.setLong(2,empleado.id()); p.setLong(3,activo.id()); p.executeUpdate(); c.commit();
            }
            assertThrows(Equipo.CitasPendientes.class,()->equipo.reemplazarHorario("a@example.test",a.id(),empleado.id(),1,List.of()));
            assertThrows(Equipo.CitasPendientes.class,()->equipo.asignar("a@example.test",a.id(),empleado.id(),activo.id(),false));
        }
    }
}
