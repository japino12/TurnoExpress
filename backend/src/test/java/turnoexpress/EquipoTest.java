package turnoexpress;

import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EquipoTest {
    private Equipo.Tramo tramo(int inicio,int fin) { return new Equipo.Tramo(LocalTime.of(inicio,0),LocalTime.of(fin,0)); }
    @Test void ordenaTramosYRespetaDescanso() {
        var manana=tramo(9,12); var tarde=tramo(13,17);
        assertEquals(List.of(manana,tarde),Equipo.tramosValidos(1,List.of(tarde,manana)));
        assertEquals(List.of(),Equipo.tramosValidos(7,List.of()));
    }
    @Test void rechazaSolapamientoHorarioInvertidoDiaInvalidoYSegundos() {
        assertThrows(IllegalArgumentException.class,()->Equipo.tramosValidos(1,List.of(tramo(9,12),tramo(11,13))));
        assertThrows(IllegalArgumentException.class,()->Equipo.tramosValidos(1,List.of(tramo(17,9))));
        assertThrows(IllegalArgumentException.class,()->Equipo.tramosValidos(8,List.of()));
        assertThrows(IllegalArgumentException.class,()->Equipo.tramosValidos(1,List.of(new Equipo.Tramo(LocalTime.of(9,0,1),LocalTime.of(10,0)))));
    }
}
