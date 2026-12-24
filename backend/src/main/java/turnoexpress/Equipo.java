package turnoexpress;

import java.sql.*;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class Equipo {
    private final Catalogo catalogo;
    public Equipo(Catalogo catalogo) { this.catalogo=catalogo; }
    public record Empleado(long id,String nombre,boolean activo) {}
    public record Asignacion(long servicioId,boolean activo) {}
    public record Tramo(LocalTime inicio,LocalTime fin) {}
    public record Horario(int dia,LocalTime inicio,LocalTime fin) {}
    public static class CitasPendientes extends RuntimeException {}

    private static final String EMPLEADO=" FROM empleado e JOIN membresia m ON m.id=e.membresia_id AND m.negocio_id=e.negocio_id JOIN usuario u ON u.id=m.usuario_id ";

    public Empleado incorporarme(String correo,long negocio) throws SQLException {
        return catalogo.transaccion(c -> {
            long membresia=Catalogo.exigirPropietario(c,correo,negocio);
            try (var p=c.prepareStatement("INSERT INTO empleado (negocio_id,membresia_id) VALUES (?,?) ON DUPLICATE KEY UPDATE id=id")) {
                p.setLong(1,negocio); p.setLong(2,membresia); p.executeUpdate();
            }
            try (var p=c.prepareStatement("SELECT e.id,u.nombre,e.activo"+EMPLEADO+" WHERE e.negocio_id=? AND e.membresia_id=?")) {
                p.setLong(1,negocio); p.setLong(2,membresia);
                try(var r=p.executeQuery()) { if(!r.next()) throw new SQLException("Empleado no encontrado"); return empleado(r); }
            }
        });
    }

    private static Empleado empleado(ResultSet r) throws SQLException {
        return new Empleado(r.getLong(1),r.getString(2),r.getBoolean(3));
    }

    public List<Empleado> listar(String correo,long negocio,long despues) throws SQLException {
        return catalogo.transaccion(c -> {
            Catalogo.exigirPropietario(c,correo,negocio);
            try(var p=c.prepareStatement("SELECT e.id,u.nombre,e.activo"+EMPLEADO+" WHERE e.negocio_id=? AND e.id>? ORDER BY e.id LIMIT 50")) {
                p.setLong(1,negocio); p.setLong(2,despues); return empleados(p);
            }
        });
    }

    public List<Empleado> publicos(long negocio,long servicio,long despues) throws SQLException {
        try(var c=catalogo.conexion(); var p=c.prepareStatement("SELECT e.id,u.nombre,e.activo"+EMPLEADO
                +" JOIN negocio n ON n.id=e.negocio_id JOIN empleado_servicio es ON es.empleado_id=e.id AND es.negocio_id=n.id JOIN servicio s ON s.id=es.servicio_id AND s.negocio_id=n.id"
                +" WHERE n.id=? AND s.id=? AND e.id>? AND n.activo=1 AND s.activo=1 AND es.activo=1 AND e.activo=1 AND m.activa=1 AND u.activo=1 ORDER BY e.id LIMIT 50")) {
            p.setLong(1,negocio); p.setLong(2,servicio); p.setLong(3,despues); return empleados(p);
        }
    }

    private static List<Empleado> empleados(PreparedStatement p) throws SQLException {
        List<Empleado> lista=new ArrayList<>();
        try(var r=p.executeQuery()) { while(r.next()) lista.add(empleado(r)); }
        return List.copyOf(lista);
    }

    // Todas las modificaciones de agenda toman este bloqueo antes de consultar citas.
    static void bloquearEmpleado(Connection c,long negocio,long empleado) throws SQLException {
        try(var p=c.prepareStatement("SELECT e.id"+EMPLEADO+" WHERE e.negocio_id=? AND e.id=? AND e.activo=1 AND m.activa=1 AND u.activo=1 FOR UPDATE")) {
            p.setLong(1,negocio); p.setLong(2,empleado);
            try(var r=p.executeQuery()) { if(!r.next()) throw new Catalogo.NoDisponible(); }
        }
    }

    private static void sinCitasFuturas(Connection c,long negocio,long empleado,Long servicio) throws SQLException {
        String sql="SELECT id FROM cita WHERE negocio_id=? AND empleado_id=? AND fin_utc>UTC_TIMESTAMP(6) AND estado<>'cancelada'";
        if(servicio!=null) sql+=" AND servicio_id=?";
        try(var p=c.prepareStatement(sql+" LIMIT 1 FOR UPDATE")) {
            p.setLong(1,negocio); p.setLong(2,empleado); if(servicio!=null) p.setLong(3,servicio);
            try(var r=p.executeQuery()) { if(r.next()) throw new CitasPendientes(); }
        }
    }

    public Asignacion asignar(String correo,long negocio,long empleado,long servicio,boolean activo) throws SQLException {
        return catalogo.transaccion(c -> {
            Catalogo.exigirPropietario(c,correo,negocio); bloquearEmpleado(c,negocio,empleado);
            try(var p=c.prepareStatement("SELECT activo FROM servicio WHERE negocio_id=? AND id=? FOR UPDATE")) {
                p.setLong(1,negocio); p.setLong(2,servicio);
                try(var r=p.executeQuery()) { if(!r.next() || (activo && !r.getBoolean(1))) throw new Catalogo.NoDisponible(); }
            }
            if(!activo) sinCitasFuturas(c,negocio,empleado,servicio);
            try(var p=c.prepareStatement("INSERT INTO empleado_servicio (negocio_id,empleado_id,servicio_id,activo) VALUES (?,?,?,?) ON DUPLICATE KEY UPDATE activo=VALUES(activo)")) {
                p.setLong(1,negocio); p.setLong(2,empleado); p.setLong(3,servicio); p.setBoolean(4,activo); p.executeUpdate();
            }
            return new Asignacion(servicio,activo);
        });
    }

    public List<Asignacion> asignaciones(String correo,long negocio,long empleado,long despues) throws SQLException {
        return catalogo.transaccion(c -> {
            Catalogo.exigirPropietario(c,correo,negocio); bloquearEmpleado(c,negocio,empleado);
            List<Asignacion> lista=new ArrayList<>();
            try(var p=c.prepareStatement("SELECT servicio_id,activo FROM empleado_servicio WHERE negocio_id=? AND empleado_id=? AND servicio_id>? ORDER BY servicio_id LIMIT 50")) {
                p.setLong(1,negocio); p.setLong(2,empleado); p.setLong(3,despues);
                try(var r=p.executeQuery()) { while(r.next()) lista.add(new Asignacion(r.getLong(1),r.getBoolean(2))); }
            }
            return List.copyOf(lista);
        });
    }

    static List<Tramo> tramosValidos(int dia,List<Tramo> tramos) {
        if(dia<1 || dia>7 || tramos==null || tramos.size()>10) throw new IllegalArgumentException();
        for(Tramo t:tramos) {
            if(t==null || t.inicio()==null || t.fin()==null || !t.inicio().isBefore(t.fin())
                    || t.inicio().getSecond()!=0 || t.fin().getSecond()!=0 || t.inicio().getNano()!=0 || t.fin().getNano()!=0) throw new IllegalArgumentException();
        }
        var ordenados=new ArrayList<>(tramos); ordenados.sort(Comparator.comparing(Tramo::inicio));
        for(int i=1;i<ordenados.size();i++) if(ordenados.get(i).inicio().isBefore(ordenados.get(i-1).fin())) throw new IllegalArgumentException();
        return List.copyOf(ordenados);
    }

    public List<Tramo> reemplazarHorario(String correo,long negocio,long empleado,int dia,List<Tramo> tramos) throws SQLException {
        List<Tramo> ordenados=tramosValidos(dia,tramos);
        return catalogo.transaccion(c -> {
            Catalogo.exigirPropietario(c,correo,negocio); bloquearEmpleado(c,negocio,empleado);
            sinCitasFuturas(c,negocio,empleado,null);
            try(var p=c.prepareStatement("DELETE FROM horario_semanal WHERE negocio_id=? AND empleado_id=? AND dia_semana=?")) {
                p.setLong(1,negocio); p.setLong(2,empleado); p.setInt(3,dia); p.executeUpdate();
            }
            try(var p=c.prepareStatement("INSERT INTO horario_semanal (negocio_id,empleado_id,dia_semana,hora_inicio,hora_fin) VALUES (?,?,?,?,?)")) {
                for(Tramo t:ordenados) { p.setLong(1,negocio); p.setLong(2,empleado); p.setInt(3,dia); p.setObject(4,t.inicio()); p.setObject(5,t.fin()); p.addBatch(); }
                if(!ordenados.isEmpty()) p.executeBatch();
            }
            return ordenados;
        });
    }

    public List<Horario> horarios(String correo,long negocio,long empleado) throws SQLException {
        return catalogo.transaccion(c -> {
            Catalogo.exigirPropietario(c,correo,negocio); bloquearEmpleado(c,negocio,empleado);
            List<Horario> lista=new ArrayList<>();
            try(var p=c.prepareStatement("SELECT dia_semana,hora_inicio,hora_fin FROM horario_semanal WHERE negocio_id=? AND empleado_id=? ORDER BY dia_semana,hora_inicio LIMIT 70")) {
                p.setLong(1,negocio); p.setLong(2,empleado);
                try(var r=p.executeQuery()) { while(r.next()) lista.add(new Horario(r.getInt(1),r.getObject(2,LocalTime.class),r.getObject(3,LocalTime.class))); }
            }
            return List.copyOf(lista);
        });
    }
}
