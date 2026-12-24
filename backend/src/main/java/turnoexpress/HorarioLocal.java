package turnoexpress;

import java.time.*;
import java.time.zone.*;
import java.util.*;

public final class HorarioLocal {
    private HorarioLocal() {
    }

    // Los horarios se convierten a UTC antes de comparar ocupaciones.
    public static Turno aUtc(long negocio, long empleado, LocalDate fecha,
            LocalTime inicio, LocalTime fin, ZoneId zona) {
        Objects.requireNonNull(fecha);
        Objects.requireNonNull(inicio);
        Objects.requireNonNull(fin);
        Objects.requireNonNull(zona);
        if (!inicio.isBefore(fin)) {
            throw new IllegalArgumentException("Horario inválido");

        }
        LocalDateTime desde = LocalDateTime.of(fecha, inicio);
        LocalDateTime hasta = LocalDateTime.of(fecha, fin);
        ZoneRules reglas = zona.getRules();
        List<ZoneOffset> offsetsInicio = reglas.getValidOffsets(desde);
        List<ZoneOffset> offsetsFin = reglas.getValidOffsets(hasta);
        if (offsetsInicio.size() != 1 || offsetsFin.size() != 1) {
            throw new IllegalArgumentException("Hora local ambigua o inexistente");

        }
        Instant desdeUtc = desde.toInstant(offsetsInicio.get(0));
        Instant hastaUtc = hasta.toInstant(offsetsFin.get(0));
        ZoneOffsetTransition cambio = reglas.nextTransition(desdeUtc);
        if (!desdeUtc.isBefore(hastaUtc) || (cambio != null && !cambio.getInstant().isAfter(hastaUtc))) {
            throw new IllegalArgumentException("La jornada cruza un cambio de zona horaria");

        }
        LocalDateTime inicioUtc = LocalDateTime.ofInstant(desdeUtc, ZoneOffset.UTC);
        LocalDateTime finUtc = LocalDateTime.ofInstant(hastaUtc, ZoneOffset.UTC);
        return new Turno(negocio, empleado, inicioUtc, finUtc);

    }
}