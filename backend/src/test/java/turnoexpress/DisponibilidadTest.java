package turnoexpress;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DisponibilidadTest {
    private static final LocalDateTime BASE = LocalDateTime.of(2027, 1, 5, 9, 0);
    private Turno turno(long negocio, long empleado, int desde, int hasta) {
        return new Turno(negocio, empleado, BASE.plusMinutes(desde), BASE.plusMinutes(hasta));

    }

    @Test
    void respetaOcupacionesYExtremos() {
        Turno jornada = turno(1, 1, 0, 180);
        List<Turno> ocupados = List.of(turno(1, 1, 60, 120), turno(2, 1, 0, 60), turno(1, 2, 0, 60));
        List<LocalDateTime> esperado = List.of(BASE, BASE.plusMinutes(30), BASE.plusMinutes(120), BASE.plusMinutes(150));
        assertEquals(esperado, Disponibilidad.calcular(jornada, 30, 30, ocupados));

    }

    @Test
    void soloOfreceServiciosCompletos() {
        assertEquals(List.of(BASE), Disponibilidad.calcular(turno(1, 1, 0, 70), 45, 30, List.of()));
        assertTrue(Disponibilidad.calcular(turno(1, 1, 0, 20), 30, 10, List.of()).isEmpty());
        
    }

    @Test
    void rechazaParametrosInvalidos() {
        Turno jornada = turno(1, 1, 0, 60);
        assertThrows(IllegalArgumentException.class, () -> Disponibilidad.calcular(jornada, 0, 10, List.of()));
        assertThrows(IllegalArgumentException.class, () -> Disponibilidad.calcular(jornada, 30, 0, List.of()));
        assertThrows(IllegalArgumentException.class, () -> Disponibilidad.calcular(turno(1, 1, 0, 10001), 1, 1, List.of()));
        assertThrows(NullPointerException.class, () -> Disponibilidad.calcular(jornada, 30, 10, null));
        assertThrows(NullPointerException.class, () -> Disponibilidad.calcular(null, 30, 10, List.of()));
    }
}