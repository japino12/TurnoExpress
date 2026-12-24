package turnoexpress;

import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class AgendaDiariaTest {
    private static final LocalDate FECHA = LocalDate.of(2027, 1, 5);
    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");

    private static AgendaDiaria.Tramo tramo(int inicio, int fin) {
        return new AgendaDiaria.Tramo(LocalTime.of(inicio, 0), LocalTime.of(fin, 0));
    }

    @Test
    void calculaTramosYFiltraBloqueos() {
        List<AgendaDiaria.Tramo> tramos = List.of(tramo(14, 15), tramo(9, 10));
        Turno bloqueo = new Turno(1, 1, LocalDateTime.of(2027, 1, 5, 14, 30), LocalDateTime.of(2027, 1, 5, 15, 0));
        Turno otroEmpleado = new Turno(1, 2, LocalDateTime.of(2027, 1, 5, 19, 0), LocalDateTime.of(2027, 1, 5, 19, 30));
        List<LocalDateTime> esperado = List.of(LocalDateTime.of(2027, 1, 5, 14, 0), LocalDateTime.of(2027, 1, 5, 19, 0),
                LocalDateTime.of(2027, 1, 5, 19, 30));
        assertEquals(esperado,
                AgendaDiaria.calcular(1, 1, FECHA, BOGOTA, tramos, 30, 30, List.of(bloqueo, otroEmpleado)));
    }

    @Test
    void rechazaTramosSolapadosEInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> AgendaDiaria.calcular(1, 1, FECHA, BOGOTA,
                List.of(tramo(10, 12), tramo(9, 11)), 30, 30, List.of()));
        assertThrows(IllegalArgumentException.class, () -> tramo(10, 10));
        assertThrows(IllegalArgumentException.class, () -> tramo(22, 1));
    }

    @Test
    void respetaCortesYValidaParametros() {
        List<AgendaDiaria.Tramo> cortes = List.of(new AgendaDiaria.Tramo(LocalTime.of(9, 0), LocalTime.of(9, 30)),
                new AgendaDiaria.Tramo(LocalTime.of(9, 30), LocalTime.of(10, 0)));
        assertTrue(AgendaDiaria.calcular(1, 1, FECHA, BOGOTA, cortes, 60, 30, List.of()).isEmpty());
        assertTrue(AgendaDiaria.calcular(1, 1, FECHA, BOGOTA, List.of(), 30, 30, List.of()).isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> AgendaDiaria.calcular(1, 1, FECHA, BOGOTA, List.of(), 0, 30, List.of()));
    }

    @Test
    void rechazaTransicionDeZona() {
        assertThrows(IllegalArgumentException.class, () -> AgendaDiaria.calcular(1, 1, LocalDate.of(2027, 3, 14),
                ZoneId.of("America/New_York"), List.of(tramo(0, 4)), 30, 30, List.of()));
    }

}
