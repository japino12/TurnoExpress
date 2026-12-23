package turnoexpress;

import java.time.LocalDateTime;
import java.util.Objects;

public record Turno(long negocio, long empleado, LocalDateTime inicio, LocalDateTime fin) {
    public Turno {
        Objects.requireNonNull(inicio);
        Objects.requireNonNull(fin);
        if (negocio <= 0 || empleado <= 0 || !inicio.isBefore(fin)) {
            throw new IllegalArgumentException("Identificadores o intervalo inválidos");
        }
    }

    // El instante final queda libre para la siguiente cita.
    public boolean entraEnConflictoCon(Turno otro) {
        return negocio == otro.negocio && empleado == otro.empleado
            && inicio.isBefore(otro.fin) && otro.inicio.isBefore(fin);
    }
}
