package turnoexpress;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

@Service
public class Catalogo {
    static final String PROPIETARIO = "PROPIETARIO";
    private final ObjectProvider<DataSource> fuentes;

    public Catalogo(ObjectProvider<DataSource> fuentes) { this.fuentes = fuentes; }

    public record Negocio(long id, String nombre, String zonaHoraria) {}
    public record Servicio(long id, long negocioId, String nombre, int duracionMinutos, BigDecimal precio, String moneda, boolean activo) {}
    public record DatosServicio(String nombre, int duracionMinutos, BigDecimal precio, String moneda, boolean activo) {}
    public static class NoDisponible extends RuntimeException {}

    Connection conexion() throws SQLException {
        DataSource fuente = fuentes.getIfAvailable();
        if (fuente == null) throw new SQLException("Base de datos no disponible");
        return fuente.getConnection();
    }

    @FunctionalInterface interface Operacion<T> { T ejecutar(Connection c) throws SQLException; }

    <T> T transaccion(Operacion<T> operacion) throws SQLException {
        try (var c = conexion()) {
            c.setAutoCommit(false);
            try {
                T resultado = operacion.ejecutar(c);
                c.commit();
                return resultado;
            } catch (SQLException | RuntimeException e) {
                try { c.rollback(); } catch (SQLException fallo) { e.addSuppressed(fallo); }
                throw e;
            }
        }
    }

    public Negocio crearNegocio(String correo, String nombre, String zona) throws SQLException {
        return transaccion(c -> {
            long usuario;
            try (var p = c.prepareStatement("SELECT id FROM usuario WHERE correo=? AND activo=1 FOR UPDATE")) {
                p.setString(1, Usuarios.correoNormalizado(correo));
                try (var r = p.executeQuery()) { if (!r.next()) throw new NoDisponible(); usuario = r.getLong(1); }
            }
            long negocio;
            try (var p = c.prepareStatement("INSERT INTO negocio (nombre,zona_horaria) VALUES (?,?)", Statement.RETURN_GENERATED_KEYS)) {
                p.setString(1,nombre); p.setString(2,zona); negocio = insertar(p);
            }
            long membresia;
            try (var p = c.prepareStatement("INSERT INTO membresia (negocio_id,usuario_id) VALUES (?,?)", Statement.RETURN_GENERATED_KEYS)) {
                p.setLong(1,negocio); p.setLong(2,usuario); membresia = insertar(p);
            }
            try (var p = c.prepareStatement("INSERT INTO rol (nombre) VALUES (?) ON DUPLICATE KEY UPDATE nombre=VALUES(nombre)")) {
                p.setString(1,PROPIETARIO); p.executeUpdate();
            }
            try (var p = c.prepareStatement("INSERT INTO membresia_rol (membresia_id,rol_id) SELECT ?,id FROM rol WHERE nombre=?")) {
                p.setLong(1,membresia); p.setString(2,PROPIETARIO);
                if (p.executeUpdate()!=1) throw new SQLException("No se pudo asignar la membresia");
            }
            return new Negocio(negocio,nombre,zona);
        });
    }

    static long insertar(PreparedStatement p) throws SQLException {
        if (p.executeUpdate()!=1) throw new SQLException("Insercion no completada");
        try (var r=p.getGeneratedKeys()) {
            if (!r.next()) throw new SQLException("Identificador no generado");
            return r.getLong(1);
        }
    }

    private static final String PROPIEDAD = " FROM negocio n JOIN membresia m ON m.negocio_id=n.id JOIN usuario u ON u.id=m.usuario_id JOIN membresia_rol mr ON mr.membresia_id=m.id JOIN rol r ON r.id=mr.rol_id WHERE n.activo=1 AND m.activa=1 AND u.activo=1 AND u.correo=? AND r.nombre=?";

    static long exigirPropietario(Connection c, String correo, long negocio) throws SQLException {
        try (var p=c.prepareStatement("SELECT m.id"+PROPIEDAD+" AND n.id=? FOR UPDATE")) {
            p.setString(1,Usuarios.correoNormalizado(correo)); p.setString(2,PROPIETARIO); p.setLong(3,negocio);
            try (var r=p.executeQuery()) { if (!r.next()) throw new NoDisponible(); return r.getLong(1); }
        }
    }

    public List<Negocio> misNegocios(String correo, long despues) throws SQLException {
        try (var c=conexion(); var p=c.prepareStatement("SELECT n.id,n.nombre,n.zona_horaria"+PROPIEDAD+" AND n.id>? ORDER BY n.id LIMIT 50")) {
            p.setString(1,Usuarios.correoNormalizado(correo)); p.setString(2,PROPIETARIO); p.setLong(3,despues);
            return negocios(p);
        }
    }

    public List<Negocio> negociosPublicos(long despues) throws SQLException {
        try (var c=conexion(); var p=c.prepareStatement("SELECT id,nombre,zona_horaria FROM negocio WHERE activo=1 AND id>? ORDER BY id LIMIT 50")) {
            p.setLong(1,despues); return negocios(p);
        }
    }

    private static List<Negocio> negocios(PreparedStatement p) throws SQLException {
        List<Negocio> lista=new ArrayList<>();
        try (var r=p.executeQuery()) { while (r.next()) lista.add(new Negocio(r.getLong(1),r.getString(2),r.getString(3))); }
        return List.copyOf(lista);
    }

    public List<Servicio> serviciosPublicos(long negocio,long despues) throws SQLException {
        try (var c=conexion(); var p=c.prepareStatement("SELECT s.id,s.negocio_id,s.nombre,s.duracion_minutos,s.precio,s.moneda,s.activo FROM servicio s JOIN negocio n ON n.id=s.negocio_id WHERE n.activo=1 AND s.activo=1 AND s.negocio_id=? AND s.id>? ORDER BY s.id LIMIT 50")) {
            p.setLong(1,negocio); p.setLong(2,despues); return servicios(p);
        }
    }

    public List<Servicio> misServicios(String correo,long negocio,long despues) throws SQLException {
        return transaccion(c -> {
            exigirPropietario(c,correo,negocio);
            try (var p=c.prepareStatement("SELECT id,negocio_id,nombre,duracion_minutos,precio,moneda,activo FROM servicio WHERE negocio_id=? AND id>? ORDER BY id LIMIT 50")) {
                p.setLong(1,negocio); p.setLong(2,despues); return servicios(p);
            }
        });
    }

    private static List<Servicio> servicios(PreparedStatement p) throws SQLException {
        List<Servicio> lista=new ArrayList<>();
        try (var r=p.executeQuery()) { while (r.next()) lista.add(new Servicio(r.getLong(1),r.getLong(2),r.getString(3),r.getInt(4),r.getBigDecimal(5),r.getString(6),r.getBoolean(7))); }
        return List.copyOf(lista);
    }

    public Servicio crearServicio(String correo,long negocio,DatosServicio d) throws SQLException {
        return transaccion(c -> {
            exigirPropietario(c,correo,negocio);
            try (var p=c.prepareStatement("INSERT INTO servicio (nombre,duracion_minutos,precio,moneda,activo,negocio_id) VALUES (?,?,?,?,?,?)",Statement.RETURN_GENERATED_KEYS)) {
                valores(p,d,negocio); return vista(insertar(p),negocio,d);
            }
        });
    }

    public Servicio modificarServicio(String correo,long negocio,long id,DatosServicio d) throws SQLException {
        return transaccion(c -> {
            exigirPropietario(c,correo,negocio);
            try (var p=c.prepareStatement("SELECT id FROM servicio WHERE negocio_id=? AND id=? FOR UPDATE")) {
                p.setLong(1,negocio); p.setLong(2,id);
                try (var r=p.executeQuery()) { if(!r.next()) throw new NoDisponible(); }
            }
            try (var p=c.prepareStatement("UPDATE servicio SET nombre=?,duracion_minutos=?,precio=?,moneda=?,activo=? WHERE negocio_id=? AND id=?")) {
                valores(p,d,negocio); p.setLong(7,id); p.executeUpdate(); return vista(id,negocio,d);
            }
        });
    }

    private static void valores(PreparedStatement p,DatosServicio d,long negocio) throws SQLException {
        p.setString(1,d.nombre()); p.setInt(2,d.duracionMinutos()); p.setBigDecimal(3,d.precio());
        p.setString(4,d.moneda()); p.setBoolean(5,d.activo()); p.setLong(6,negocio);
    }

    private static Servicio vista(long id,long negocio,DatosServicio d) {
        return new Servicio(id,negocio,d.nombre(),d.duracionMinutos(),d.precio(),d.moneda(),d.activo());
    }
}
