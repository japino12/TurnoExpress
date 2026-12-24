package turnoexpress;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class Disponibilidad {
    // Jornada y ocupaciones deben usar la misma escala de tiempo.
    public static List<LocalDateTime> calcular(Turno jornada, int duracionMinutos, int pasoMinutos,
            List<Turno> ocupados) {
        Objects.requireNonNull(jornada);
        List<Turno> intervalos = List.copyOf(ocupados);
        if (duracionMinutos <= 0 || pasoMinutos <= 0)
            throw new IllegalArgumentException("Duración y paso deben ser positivos");
        Duration ventana = Duration.between(jornada.inicio(), jornada.fin());
        if (ventana.toMinutes() / pasoMinutos > 10000)
            throw new IllegalArgumentException("Demasiados intervalos");
        long ultimo = ventana.toMinutes() - duracionMinutos;
        List<LocalDateTime> libres = new ArrayList<>();
        for (long desplazamiento = 0; desplazamiento <= ultimo; desplazamiento += pasoMinutos) {
            LocalDateTime inicio = jornada.inicio().plusMinutes(desplazamiento);
            Turno candidato = new Turno(jornada.negocio(), jornada.empleado(), inicio,
                    inicio.plusMinutes(duracionMinutos));
            if (intervalos.stream().noneMatch(candidato::entraEnConflictoCon))
                libres.add(inicio);

        }
        return List.copyOf(libres);

    }
}