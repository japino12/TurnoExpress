package turnoexpress;

import static org.junit.jupiter.api.Assertions.*;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.Test;

class HorarioLocalTest {
    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    private static final ZoneId NY = ZoneId.of("America/New_York");

    @Test
    void convierteYComparaEnUtc() {
        LocalDate fecha = LocalDate.of(2027, 1, 5);
        Turno jornada = HorarioLocal.aUtc(1, 2, fecha, LocalTime.of(9, 0), LocalTime.of(10, 0), BOGOTA);
        assertEquals(LocalDateTime.of(2027, 1, 5, 14, 0), jornada.inicio());
        assertEquals(LocalDateTime.of(2027, 1, 5, 15, 0), jornada.fin());
        Turno bloqueo = new Turno(1, 2, jornada.inicio().plusMinutes(30), jornada.fin());
        assertEquals(List.of(jornada.inicio()), Disponibilidad.calcular(jornada, 30, 30, List.of(bloqueo)));

    }

    private Turno enNY(LocalDate fecha, LocalTime inicio, LocalTime fin) {
        return HorarioLocal.aUtc(1, 2, fecha, inicio, fin, NY);

    }

    @Test
    void rechazaExtremosAmbiguosOInexistentes() {
        LocalDate primavera = LocalDate.of(2027, 3, 14);
        LocalDate otono = LocalDate.of(2027, 11, 7);
        assertThrows(IllegalArgumentException.class, () -> enNY(primavera, LocalTime.of(2, 30), LocalTime.of(4, 0)));
        assertThrows(IllegalArgumentException.class, () -> enNY(otono, LocalTime.of(1, 30), LocalTime.of(3, 0)));

    }

    @Test
    void rechazaJornadasQueCruzanUnCambio() {
        LocalDate primavera = LocalDate.of(2027, 3, 14);
        LocalDate otono = LocalDate.of(2027, 11, 7);
        assertThrows(IllegalArgumentException.class, () -> enNY(primavera, LocalTime.of(1, 0), LocalTime.of(4, 0)));
        assertThrows(IllegalArgumentException.class, () -> enNY(otono, LocalTime.of(0, 0), LocalTime.of(3, 0)));
        assertThrows(IllegalArgumentException.class, () -> enNY(primavera, LocalTime.of(1, 0), LocalTime.of(3, 0)));

    }

    @Test
    void aceptaJornadaDespuesDelCambio() {
        LocalDate fecha = LocalDate.of(2027, 3, 14);
        Turno jornada = enNY(fecha, LocalTime.of(3, 0), LocalTime.of(4, 0));
        assertEquals(LocalDateTime.of(2027, 3, 14, 7, 0), jornada.inicio());
        assertEquals(LocalDateTime.of(2027, 3, 14, 8, 0), jornada.fin());

    }

    @Test
    void validaLaJornada() {
        LocalDate fecha = LocalDate.of(2027, 1, 5);
        assertThrows(IllegalArgumentException.class, () -> enNY(fecha, LocalTime.NOON, LocalTime.NOON));
        assertThrows(IllegalArgumentException.class, () -> enNY(fecha, LocalTime.of(18, 0), LocalTime.of(9, 0)));

    }
}