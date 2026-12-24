package turnoexpress;

import java.sql.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class GestionCitas {
    public enum Estado {
        confirmada, cancelada, completada, inasistencia;
    }
    public record Vista(Reservas.Cita cita,String cliente,String profesional,String servicio) {}
    public record Pagina(LocalDate desde,LocalDate hasta,String zonaHoraria,List<Vista> citas,Long siguiente) {}
    private final Catalogo catalogo;
    private final Clock reloj;
    @Autowired public GestionCitas(Catalogo catalogo) { this(catalogo,Clock.systemUTC()); }
    GestionCitas(Catalogo catalogo,Clock reloj) { this.catalogo=catalogo; this.reloj=reloj; }

    private static final String CAMPOS="c.id,c.negocio_id,c.empleado_id,c.servicio_id,c.inicio_utc,c.fin_utc,c.estado,c.precio,c.moneda,c.duracion_minutos,u.nombre,prof.nombre,s.nombre";
    private static final String TABLAS=" FROM cita c JOIN usuario u ON u.id=c.cliente_id JOIN empleado e ON e.id=c.empleado_id AND e.negocio_id=c.negocio_id JOIN membresia m ON m.id=e.membresia_id AND m.negocio_id=c.negocio_id JOIN usuario prof ON prof.id=m.usuario_id JOIN servicio s ON s.id=c.servicio_id AND s.negocio_id=c.negocio_id";

    public Pagina listar(String correo,long negocio,LocalDate desde,LocalDate hasta,Long empleado,Estado estado,long despues) throws SQLException {
        if(negocio<=0 || despues<0 || (empleado!=null && empleado<=0) || (desde==null && hasta!=null)) throw new IllegalArgumentException();
        return catalogo.transaccion(c -> {
            Catalogo.exigirPropietario(c,correo,negocio);
            ZoneId zona;
            try(var p=c.prepareStatement("SELECT zona_horaria FROM negocio WHERE id=?")) {
                p.setLong(1,negocio);
                try(var r=p.executeQuery()) { if(!r.next()) throw new Catalogo.NoDisponible(); zona=ZoneId.of(r.getString(1)); }
            }
            LocalDate inicio=desde==null?LocalDate.now(reloj.withZone(zona)):desde;
            LocalDate fin=hasta==null?inicio:hasta;
            if(inicio.getYear()<1000 || fin.getYear()>9998 || fin.isBefore(inicio) || fin.isAfter(inicio.plusDays(90))) throw new IllegalArgumentException();
            if(empleado!=null) {
                try(var p=c.prepareStatement("SELECT id FROM empleado WHERE negocio_id=? AND id=?")) {
                    p.setLong(1,negocio); p.setLong(2,empleado);
                    try(var r=p.executeQuery()) { if(!r.next()) throw new Catalogo.NoDisponible(); }
                }
            }
            String sql="SELECT "+CAMPOS+TABLAS+" WHERE c.negocio_id=? AND c.inicio_utc>=? AND c.inicio_utc<? AND c.id>?"
                    +(empleado==null?"":" AND c.empleado_id=?")+(estado==null?"":" AND c.estado=?")+" ORDER BY c.id LIMIT 51";
            List<Vista> lista=new ArrayList<>();
            try(var p=c.prepareStatement(sql)) {
                p.setLong(1,negocio); p.setObject(2,utc(inicio.atStartOfDay(zona).toInstant()));
                p.setObject(3,utc(fin.plusDays(1).atStartOfDay(zona).toInstant())); p.setLong(4,despues);
                int i=5; if(empleado!=null) p.setLong(i++,empleado); if(estado!=null) p.setString(i,estado.name());
                try(var r=p.executeQuery()) { while(r.next()) lista.add(leer(r)); }
            }
            Long siguiente=null;
            if(lista.size()==51) { lista.removeLast(); siguiente=lista.getLast().cita().id(); }
            return new Pagina(inicio,fin,zona.getId(),List.copyOf(lista),siguiente);
        });
    }

    public Vista cambiar(String correo,long negocio,long id,Estado destino) throws SQLException {
        if(negocio<=0 || id<=0 || destino==null || destino==Estado.confirmada) throw new IllegalArgumentException();
        return catalogo.transaccion(c -> {
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            Catalogo.exigirPropietario(c,correo,negocio);
            long empleado;
            try(var p=c.prepareStatement("SELECT empleado_id FROM cita WHERE negocio_id=? AND id=?")) {
                p.setLong(1,negocio); p.setLong(2,id);
                try(var r=p.executeQuery()) { if(!r.next()) throw new Catalogo.NoDisponible(); empleado=r.getLong(1); }
            }
            Reservas.bloquearEmpleadoHistorico(c,negocio,empleado);
            Vista anterior;
            try(var p=c.prepareStatement("SELECT "+CAMPOS+TABLAS+" WHERE c.negocio_id=? AND c.id=? FOR UPDATE")) {
                p.setLong(1,negocio); p.setLong(2,id);
                try(var r=p.executeQuery()) { if(!r.next()) throw new Catalogo.NoDisponible(); anterior=leer(r); }
            }
            var cita=anterior.cita();
            if(cita.estado().equals(destino.name())) return anterior;
            validarCambio(cita,destino,reloj.instant());
            try(var p=c.prepareStatement("UPDATE cita SET estado=? WHERE negocio_id=? AND id=? AND estado='confirmada'")) {
                p.setString(1,destino.name()); p.setLong(2,negocio); p.setLong(3,id);
                if(p.executeUpdate()!=1) throw new Reservas.Conflicto();
            }
            return new Vista(new Reservas.Cita(cita.id(),cita.negocioId(),cita.empleadoId(),cita.servicioId(),cita.inicioUtc(),cita.finUtc(),destino.name(),cita.precio(),cita.moneda(),cita.duracionMinutos()),anterior.cliente(),anterior.profesional(),anterior.servicio());
        });
    }

    static void validarCambio(Reservas.Cita cita,Estado destino,Instant ahora) {
        if(!"confirmada".equals(cita.estado()) || destino==null || destino==Estado.confirmada) throw new Reservas.Conflicto();
        if(destino==Estado.cancelada ? !ahora.isBefore(Instant.parse(cita.inicioUtc())) : ahora.isBefore(Instant.parse(cita.finUtc()))) throw new Reservas.Conflicto();
    }
    private static LocalDateTime utc(Instant i) { return LocalDateTime.ofInstant(i,ZoneOffset.UTC); }
    private static Vista leer(ResultSet r) throws SQLException { return new Vista(Reservas.leer(r),r.getString(11),r.getString(12),r.getString(13)); }
}
