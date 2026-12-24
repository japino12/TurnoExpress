package turnoexpress;

import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static turnoexpress.GestionCitas.Estado.*;

class GestionCitasTest {
    static final Instant INICIO=Instant.parse("2026-12-28T14:00:00Z"), FIN=INICIO.plusSeconds(1800);
    static Reservas.Cita cita(String estado) { return new Reservas.Cita(4,1,2,3,INICIO.toString(),FIN.toString(),estado,new BigDecimal("25000.00"),"COP",30); }

    @Test void soloCancelarAntesDelInicio() {
        assertDoesNotThrow(()->GestionCitas.validarCambio(cita("confirmada"),cancelada,INICIO.minusSeconds(1)));
        assertThrows(Reservas.Conflicto.class,()->GestionCitas.validarCambio(cita("confirmada"),cancelada,INICIO));
    }
    @Test void resultadosSoloDespuesDelFinal() {
        for(var estado:new GestionCitas.Estado[]{completada,inasistencia}) {
            assertThrows(Reservas.Conflicto.class,()->GestionCitas.validarCambio(cita("confirmada"),estado,FIN.minusSeconds(1)));
            assertDoesNotThrow(()->GestionCitas.validarCambio(cita("confirmada"),estado,FIN));
        }
    }
    @Test void estadosFinalesNoSeReactivanNiAlteran() {
        for(var origen:new String[]{"cancelada","completada","inasistencia"})
            for(var destino:GestionCitas.Estado.values())
                assertThrows(Reservas.Conflicto.class,()->GestionCitas.validarCambio(cita(origen),destino,FIN));
        assertThrows(Reservas.Conflicto.class,()->GestionCitas.validarCambio(cita("confirmada"),confirmada,FIN));
    }
}
