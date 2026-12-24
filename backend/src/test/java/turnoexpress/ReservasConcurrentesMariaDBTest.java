package turnoexpress;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.time.*;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.*;
import static org.mockito.Mockito.*;

class ReservasConcurrentesMariaDBTest {
    @Test @SuppressWarnings("unchecked")
    void dosConexionesSoloPuedenConfirmarUnaCita() throws Exception {
        String url=System.getenv("TE_TEST_DB_URL"), usuario=System.getenv("TE_TEST_DB_USER"), clave=System.getenv().getOrDefault("TE_TEST_DB_PASSWORD","");
        assumeTrue(url!=null && usuario!=null && "1".equals(System.getenv("TE_TEST_CONCURRENCY")),"Requiere autorizacion de esquema aislado de prueba");
        // Identificador generado internamente, no configurable: únicamente se elimina el esquema que acabamos de crear.
        String esquema="te_test_reservas_"+UUID.randomUUID().toString().replace("-","");
        try(var admin=DriverManager.getConnection(url,usuario,clave); var adminSql=admin.createStatement()) {
            adminSql.executeUpdate("CREATE DATABASE `"+esquema+"`");
            try(var aislada=DriverManager.getConnection(url,usuario,clave)) {
                aislada.setCatalog(esquema);
                try(var sql=aislada.createStatement()) {
                try(var r=sql.executeQuery("SELECT DATABASE()")) { assertTrue(r.next()); assertEquals(esquema,r.getString(1)); }
                String ddl=Files.readString(Path.of("..","schema.sql")).lines()
                        .filter(linea->!linea.strip().startsWith("--") && !linea.strip().equalsIgnoreCase("USE turnoexpress;"))
                        .reduce("",(a,b)->a+"\n"+b);
                for(String instruccion:ddl.split(";")) if(!instruccion.isBlank()) sql.executeUpdate(instruccion);
                sql.executeUpdate("INSERT INTO usuario (nombre,correo,clave_hash) VALUES ('Dueño','dueno@example.test','ficticio'),('Cliente A','a@example.test','ficticio'),('Cliente B','b@example.test','ficticio')");
                ObjectProvider<DataSource> fuentes=mock(ObjectProvider.class); DataSource fuente=mock(DataSource.class);
                when(fuentes.getIfAvailable()).thenReturn(fuente);
                when(fuente.getConnection()).thenAnswer(inv -> {
                    Connection c=DriverManager.getConnection(url,usuario,clave);
                    try { c.setCatalog(esquema); try(var s=c.createStatement()) { s.execute("SET SESSION innodb_lock_wait_timeout=5"); } return c; }
                    catch(SQLException e) { c.close(); throw e; }
                });
                var catalogo=new Catalogo(fuentes); var equipo=new Equipo(catalogo);
                var negocio=catalogo.crearNegocio("dueno@example.test","Barberia ficticia","America/Bogota");
                var empleado=equipo.incorporarme("dueno@example.test",negocio.id());
                var servicio=catalogo.crearServicio("dueno@example.test",negocio.id(),new Catalogo.DatosServicio("Corte",30,new BigDecimal("25000.00"),"COP",true));
                equipo.asignar("dueno@example.test",negocio.id(),empleado.id(),servicio.id(),true);
                equipo.reemplazarHorario("dueno@example.test",negocio.id(),empleado.id(),1,List.of(new Equipo.Tramo(LocalTime.of(9,0),LocalTime.of(10,0))));
                var reservas=new Reservas(catalogo,Clock.fixed(Instant.parse("2026-12-23T15:00:00Z"),ZoneOffset.UTC));
                Instant inicio=Instant.parse("2026-12-28T14:00:00Z");
                CyclicBarrier barrera=new CyclicBarrier(2);
                ExecutorService hilos=Executors.newFixedThreadPool(2);
                try {
                    Callable<Boolean> a=()->intentar(reservas,barrera,"a@example.test",negocio.id(),empleado.id(),servicio.id(),inicio);
                    Callable<Boolean> b=()->intentar(reservas,barrera,"b@example.test",negocio.id(),empleado.id(),servicio.id(),inicio);
                    var uno=hilos.submit(a); var dos=hilos.submit(b);
                    assertNotEquals(uno.get(15,TimeUnit.SECONDS),dos.get(15,TimeUnit.SECONDS));
                } finally { hilos.shutdownNow(); assertTrue(hilos.awaitTermination(15,TimeUnit.SECONDS)); }
                try(var r=sql.executeQuery("SELECT COUNT(*) FROM cita WHERE estado='confirmada'")) { assertTrue(r.next()); assertEquals(1,r.getInt(1)); }
                }
            } finally { adminSql.executeUpdate("DROP DATABASE `"+esquema+"`"); }
        }
    }
    private static boolean intentar(Reservas reservas,CyclicBarrier barrera,String correo,long negocio,long empleado,long servicio,Instant inicio) throws Exception {
        barrera.await(5,TimeUnit.SECONDS);
        try { reservas.crear(correo,negocio,empleado,servicio,inicio); return true; }
        catch(Reservas.Conflicto e) { return false; }
    }
}
