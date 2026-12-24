package turnoexpress;

import java.time.*;
import java.util.*;

public final class AgendaDiaria {
    private AgendaDiaria() {
    }

    public record Tramo(LocalTime inicio, LocalTime fin) {
        public Tramo {
            Objects.requireNonNull(inicio);
            Objects.requireNonNull(fin);
            if (!inicio.isBefore(fin))
                throw new IllegalArgumentException("Tramo inválido");

        }
    }

    public static List<LocalDateTime> calcular(long negocio, long empleado, LocalDate fecha, ZoneId zona,
            List<Tramo> tramos, int duracionMinutos, int pasoMinutos, List<Turno> ocupados) {
        Objects.requireNonNull(fecha);
        Objects.requireNonNull(zona);
        if (duracionMinutos <= 0 || pasoMinutos <= 0)
            throw new IllegalArgumentException("Duración y paso deben ser positivos");
        List<Tramo> ordenados = new ArrayList<>(List.copyOf(tramos));
        List<Turno> bloqueos = List.copyOf(ocupados);
        ordenados.sort(Comparator.comparing(Tramo::inicio));
        for (int i = 1; i < ordenados.size(); i++)
            if (ordenados.get(i).inicio().isBefore(ordenados.get(i - 1).fin()))
                throw new IllegalArgumentException("Tramos solapados");
        List<LocalDateTime> libres = new ArrayList<>();
        for (Tramo tramo : ordenados)
            libres.addAll(Disponibilidad.calcular(
                    HorarioLocal.aUtc(negocio, empleado, fecha, tramo.inicio(), tramo.fin(), zona), duracionMinutos,
                    pasoMinutos, bloqueos));
        return List.copyOf(libres);

    }
}