package turnoexpress;

import java.sql.*;
import java.time.*;
import java.util.*;
import javax.sql.DataSource;

public final class DatosAgenda {
    public static final class OfertaNoDisponible extends IllegalArgumentException {
        OfertaNoDisponible() { super("Negocio, empleado o servicio no disponible"); }
    }
    private final DataSource fuente;

    public DatosAgenda(DataSource fuente) {
        this.fuente = Objects.requireNonNull(fuente);
    }

    public List<LocalDateTime> calcular(long negocio, long empleado, long servicio, LocalDate fecha, int pasoMinutos)
            throws SQLException {
        if (negocio <= 0 || empleado <= 0 || servicio <= 0 || pasoMinutos <= 0)
            throw new IllegalArgumentException("Identificadores o paso invalidos");
        Objects.requireNonNull(fecha);
        try (Connection c = fuente.getConnection()) {
            c.setReadOnly(true);
            c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            c.setAutoCommit(false);
            try {
                return calcular(c, negocio, empleado, servicio, fecha, pasoMinutos);
            } finally {
                c.rollback();
            }
        }
    }

    static List<LocalDateTime> calcular(Connection c, long negocio, long empleado, long servicio, LocalDate fecha,
            int pasoMinutos) throws SQLException {
        String zona;
        int duracion;
        String cabecera = "SELECT n.zona_horaria, s.duracion_minutos FROM negocio n JOIN empleado e ON e.negocio_id=n.id JOIN membresia m ON m.id=e.membresia_id AND m.negocio_id=n.id JOIN usuario u ON u.id=m.usuario_id JOIN empleado_servicio es ON es.empleado_id=e.id AND es.negocio_id=n.id JOIN servicio s ON s.id=es.servicio_id AND s.negocio_id=n.id WHERE n.id=? AND e.id=? AND s.id=? AND n.activo=1 AND e.activo=1 AND m.activa=1 AND u.activo=1 AND s.activo=1 AND es.activo=1";
        try (PreparedStatement p = c.prepareStatement(cabecera)) {
            p.setLong(1, negocio);
            p.setLong(2, empleado);
            p.setLong(3, servicio);
            try (ResultSet r = p.executeQuery()) {
                if (!r.next())
                    throw new OfertaNoDisponible();
                zona = r.getString(1);
                duracion = r.getInt(2);
            }
        }
        ZoneId zone = ZoneId.of(zona);
        List<AgendaDiaria.Tramo> tramos = new ArrayList<>();
        try (PreparedStatement p = c.prepareStatement(
                "SELECT hora_inicio, hora_fin FROM horario_semanal WHERE negocio_id=? AND empleado_id=? AND dia_semana=? ORDER BY hora_inicio")) {
            p.setLong(1, negocio);
            p.setLong(2, empleado);
            p.setInt(3, fecha.getDayOfWeek().getValue());
            try (ResultSet r = p.executeQuery()) {
                while (r.next())
                    tramos.add(
                            new AgendaDiaria.Tramo(r.getObject(1, LocalTime.class), r.getObject(2, LocalTime.class)));
            }
        }
        LocalDateTime desde = LocalDateTime.ofInstant(fecha.atStartOfDay(zone).toInstant(), ZoneOffset.UTC);
        LocalDateTime hasta = LocalDateTime.ofInstant(fecha.plusDays(1).atStartOfDay(zone).toInstant(), ZoneOffset.UTC);
        List<Turno> ocupados = new ArrayList<>();
        String intervalos = "SELECT inicio_utc, fin_utc FROM bloqueo WHERE negocio_id=? AND empleado_id=? AND inicio_utc<? AND fin_utc>? UNION ALL SELECT inicio_utc, fin_utc FROM cita WHERE negocio_id=? AND empleado_id=? AND inicio_utc<? AND fin_utc>? AND estado <> 'cancelada'";
        try (PreparedStatement p = c.prepareStatement(intervalos)) {
            for (int i : new int[] { 1, 5 }) {
                p.setLong(i, negocio);
                p.setLong(i + 1, empleado);
                p.setObject(i + 2, hasta);
                p.setObject(i + 3, desde);
            }
            try (ResultSet r = p.executeQuery()) {
                while (r.next())
                    ocupados.add(new Turno(negocio, empleado, r.getObject(1, LocalDateTime.class),
                            r.getObject(2, LocalDateTime.class)));
            }
        }
        return AgendaDiaria.calcular(negocio, empleado, fecha, zone, tramos, duracion, pasoMinutos, ocupados);
    }
}
