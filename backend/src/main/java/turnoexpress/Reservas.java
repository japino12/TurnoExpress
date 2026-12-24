package turnoexpress;

import java.math.BigDecimal;
import java.sql.*;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

@Service
public class Reservas {
    private final Catalogo catalogo;
    private final Clock reloj;
    @Autowired public Reservas(Catalogo catalogo) { this(catalogo,Clock.systemUTC()); }
    Reservas(Catalogo catalogo,Clock reloj) { this.catalogo=catalogo; this.reloj=reloj; }

    public record Cita(long id,long negocioId,long empleadoId,long servicioId,String inicioUtc,String finUtc,
            String estado,BigDecimal precio,String moneda,int duracionMinutos) {}
    public record CitaDetalle(@JsonUnwrapped Cita cita,String negocio,String servicio,String profesional,String zonaHoraria) {}
    public static class Conflicto extends RuntimeException {}
    private static final String CAMPOS="c.id,c.negocio_id,c.empleado_id,c.servicio_id,c.inicio_utc,c.fin_utc,c.estado,c.precio,c.moneda,c.duracion_minutos";
    private static final String PROPIA=" FROM cita c JOIN usuario u ON u.id=c.cliente_id WHERE u.correo=? AND u.activo=1";

    private static long cliente(Connection c,String correo) throws SQLException {
        try(var p=c.prepareStatement("SELECT id FROM usuario WHERE correo=? AND activo=1 FOR UPDATE")) {
            p.setString(1,Usuarios.correoNormalizado(correo));
            try(var r=p.executeQuery()) { if(!r.next()) throw new Catalogo.NoDisponible(); return r.getLong(1); }
        }
    }

    private static String zonaNegocio(Connection c,long negocio) throws SQLException {
        try(var p=c.prepareStatement("SELECT zona_horaria FROM negocio WHERE id=? AND activo=1 FOR UPDATE")) {
            p.setLong(1,negocio);
            try(var r=p.executeQuery()) { if(!r.next()) throw new Catalogo.NoDisponible(); return r.getString(1); }
        }
    }

    public Cita crear(String correo,long negocio,long empleado,long servicio,Instant inicio) throws SQLException {
        if(negocio<=0 || empleado<=0 || servicio<=0 || inicio==null || !inicio.isAfter(reloj.instant())
                || inicio.getNano()!=0 || inicio.getEpochSecond()%60!=0
                || inicio.isAfter(reloj.instant().plus(Duration.ofDays(DisponibilidadController.HORIZONTE_DIAS+2)))) throw new IllegalArgumentException();
        return catalogo.transaccion(c -> {
            // Lecturas del horario y citas despues de adquirir el bloqueo, con datos confirmados actuales.
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            ZoneId zona=ZoneId.of(zonaNegocio(c,negocio));
            Equipo.bloquearEmpleado(c,negocio,empleado);
            long cliente=cliente(c,correo);
            int duracion; BigDecimal precio; String moneda;
            try(var p=c.prepareStatement("SELECT s.duracion_minutos,s.precio,s.moneda FROM servicio s JOIN empleado_servicio es ON es.servicio_id=s.id AND es.negocio_id=s.negocio_id WHERE s.negocio_id=? AND s.id=? AND es.empleado_id=? AND s.activo=1 AND es.activo=1 FOR UPDATE")) {
                p.setLong(1,negocio); p.setLong(2,servicio); p.setLong(3,empleado);
                try(var r=p.executeQuery()) {
                    if(!r.next()) throw new Catalogo.NoDisponible();
                    duracion=r.getInt(1); precio=r.getBigDecimal(2); moneda=r.getString(3);
                }
            }
            LocalDate fecha=inicio.atZone(zona).toLocalDate();
            LocalDate hoy=LocalDate.now(reloj);
            if(fecha.isBefore(hoy.minusDays(1)) || fecha.isAfter(hoy.plusDays(DisponibilidadController.HORIZONTE_DIAS))
                    || !inicio.isAfter(reloj.instant())) throw new Conflicto();
            LocalDateTime inicioUtc=LocalDateTime.ofInstant(inicio,ZoneOffset.UTC);
            List<LocalDateTime> libres;
            try { libres=DatosAgenda.calcular(c,negocio,empleado,servicio,fecha,DisponibilidadController.PASO_MINUTOS); }
            catch(DatosAgenda.OfertaNoDisponible e) { throw new Catalogo.NoDisponible(); }
            if(!libres.contains(inicioUtc)) throw new Conflicto();
            LocalDateTime fin=inicioUtc.plusMinutes(duracion);
            try(var p=c.prepareStatement("INSERT INTO cita (negocio_id,cliente_id,empleado_id,servicio_id,inicio_utc,fin_utc,estado,precio,moneda,duracion_minutos) VALUES (?,?,?,?,?,?,'confirmada',?,?,?)",Statement.RETURN_GENERATED_KEYS)) {
                p.setLong(1,negocio); p.setLong(2,cliente); p.setLong(3,empleado); p.setLong(4,servicio);
                p.setObject(5,inicioUtc); p.setObject(6,fin); p.setBigDecimal(7,precio); p.setString(8,moneda); p.setInt(9,duracion);
                long id=Catalogo.insertar(p);
                return new Cita(id,negocio,empleado,servicio,inicio.toString(),fin.toInstant(ZoneOffset.UTC).toString(),"confirmada",precio,moneda,duracion);
            }
        });
    }

    public List<Cita> listar(String correo,long despues) throws SQLException {
        try(var c=catalogo.conexion(); var p=c.prepareStatement("SELECT "+CAMPOS+PROPIA+" AND c.id>? ORDER BY c.id LIMIT 50")) {
            p.setString(1,Usuarios.correoNormalizado(correo)); p.setLong(2,despues);
            List<Cita> lista=new ArrayList<>();
            try(var r=p.executeQuery()) { while(r.next()) lista.add(leer(r)); }
            return List.copyOf(lista);
        }
    }

    public List<CitaDetalle> listarDetalle(String correo,long despues) throws SQLException {
        String sql="SELECT "+CAMPOS+",n.nombre,s.nombre,prof.nombre,n.zona_horaria FROM cita c JOIN usuario u ON u.id=c.cliente_id"
                +" JOIN negocio n ON n.id=c.negocio_id JOIN servicio s ON s.id=c.servicio_id AND s.negocio_id=c.negocio_id"
                +" JOIN empleado e ON e.id=c.empleado_id AND e.negocio_id=c.negocio_id JOIN membresia m ON m.id=e.membresia_id AND m.negocio_id=c.negocio_id"
                +" JOIN usuario prof ON prof.id=m.usuario_id WHERE u.correo=? AND u.activo=1 AND c.id>? ORDER BY c.id LIMIT 50";
        try(var c=catalogo.conexion();var p=c.prepareStatement(sql)) {
            p.setString(1,Usuarios.correoNormalizado(correo));p.setLong(2,despues);
            List<CitaDetalle> lista=new ArrayList<>();
            try(var r=p.executeQuery()) { while(r.next()) lista.add(new CitaDetalle(leer(r),r.getString(11),r.getString(12),r.getString(13),r.getString(14))); }
            return List.copyOf(lista);
        }
    }

    static Cita leer(ResultSet r) throws SQLException {
        return new Cita(r.getLong(1),r.getLong(2),r.getLong(3),r.getLong(4),
                r.getObject(5,LocalDateTime.class).toInstant(ZoneOffset.UTC).toString(),r.getObject(6,LocalDateTime.class).toInstant(ZoneOffset.UTC).toString(),
                r.getString(7),r.getBigDecimal(8),r.getString(9),r.getInt(10));
    }

    public Cita cancelar(String correo,long id) throws SQLException {
        return catalogo.transaccion(c -> {
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            Cita primera=propia(c,correo,id,false);
            // La cancelacion también debe liberar el hueco bajo el bloqueo de ese empleado, aunque esté inactivo.
            try(var p=c.prepareStatement("SELECT id FROM negocio WHERE id=? FOR UPDATE")) {
                p.setLong(1,primera.negocioId());
                try(var r=p.executeQuery()) { if(!r.next()) throw new Catalogo.NoDisponible(); }
            }
            bloquearEmpleadoHistorico(c,primera.negocioId(),primera.empleadoId());
            long cliente=cliente(c,correo);
            Cita cita=propia(c,correo,id,true);
            if("cancelada".equals(cita.estado())) return cita;
            if(!"confirmada".equals(cita.estado()) || !Instant.parse(cita.inicioUtc()).isAfter(reloj.instant())) throw new Conflicto();
            try(var p=c.prepareStatement("UPDATE cita SET estado='cancelada' WHERE id=? AND cliente_id=? AND estado='confirmada'")) {
                p.setLong(1,id); p.setLong(2,cliente);
                if(p.executeUpdate()!=1) throw new Conflicto();
            }
            return new Cita(cita.id(),cita.negocioId(),cita.empleadoId(),cita.servicioId(),cita.inicioUtc(),cita.finUtc(),"cancelada",cita.precio(),cita.moneda(),cita.duracionMinutos());
        });
    }

    static void bloquearEmpleadoHistorico(Connection c,long negocio,long empleado) throws SQLException {
        try(var p=c.prepareStatement("SELECT id FROM empleado WHERE negocio_id=? AND id=? FOR UPDATE")) {
            p.setLong(1,negocio); p.setLong(2,empleado);
            try(var r=p.executeQuery()) { if(!r.next()) throw new Catalogo.NoDisponible(); }
        }
    }

    private static Cita propia(Connection c,String correo,long id,boolean bloqueo) throws SQLException {
        try(var p=c.prepareStatement("SELECT "+CAMPOS+PROPIA+" AND c.id=?"+(bloqueo?" FOR UPDATE":""))) {
            p.setString(1,Usuarios.correoNormalizado(correo)); p.setLong(2,id);
            try(var r=p.executeQuery()) { if(!r.next()) throw new Catalogo.NoDisponible(); return leer(r); }
        }
    }
}
