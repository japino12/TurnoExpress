package turnoexpress;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class DisponibilidadControllerTest {
    private static final String URL = "/api/disponibilidad";
    private static final String SOLICITUD = "?negocioId=1&empleadoId=2&servicioId=3&fecha=2026-12-28";
    private ObjectProvider<DataSource> fuentes;
    private DataSource fuente;
    private MockMvc mvc;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void preparar() {
        fuentes = mock(ObjectProvider.class);
        fuente = mock(DataSource.class);
        when(fuentes.getIfAvailable()).thenReturn(fuente);
        var reloj = Clock.fixed(Instant.parse("2026-12-28T14:05:00Z"), ZoneOffset.UTC);
        mvc = MockMvcBuilders.standaloneSetup(new DisponibilidadController(fuentes, reloj)).build();
    }

    @Test
    void devuelveSoloHorasFuturasEnUtc() throws Exception {
        Connection c = mock(Connection.class);
        PreparedStatement cabecera = mock(PreparedStatement.class), horarios = mock(PreparedStatement.class),
                intervalos = mock(PreparedStatement.class);
        ResultSet oferta = mock(ResultSet.class), jornada = mock(ResultSet.class), ocupados = mock(ResultSet.class);
        when(fuente.getConnection()).thenReturn(c);
        when(c.prepareStatement(anyString())).thenReturn(cabecera, horarios, intervalos);
        when(cabecera.executeQuery()).thenReturn(oferta);
        when(oferta.next()).thenReturn(true);
        when(oferta.getString(1)).thenReturn("America/Bogota");
        when(oferta.getInt(2)).thenReturn(30);
        when(horarios.executeQuery()).thenReturn(jornada);
        when(jornada.next()).thenReturn(true, false);
        when(jornada.getObject(1, LocalTime.class)).thenReturn(LocalTime.of(9, 0));
        when(jornada.getObject(2, LocalTime.class)).thenReturn(LocalTime.of(10, 0));
        when(intervalos.executeQuery()).thenReturn(ocupados);
        mvc.perform(get(URL + SOLICITUD)).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.fecha").value("2026-12-28"))
                .andExpect(jsonPath("$.pasoMinutos").value(15))
                .andExpect(jsonPath("$.iniciosUtc.length()").value(2))
                .andExpect(jsonPath("$.iniciosUtc[0]").value("2026-12-28T14:15:00Z"))
                .andExpect(jsonPath("$.iniciosUtc[1]").value("2026-12-28T14:30:00Z"));
        verify(cabecera).setLong(1, 1);
        verify(cabecera).setLong(2, 2);
        verify(cabecera).setLong(3, 3);
        verify(c).close();
    }

    @Test
    void rechazaIdsFechasYParametrosInvalidosSinConsultar() throws Exception {
        for (String consulta : new String[]{SOLICITUD.replace("negocioId=1", "negocioId=0"),
                SOLICITUD.replace("2026-12-28", "2025-01-01"),
                SOLICITUD.replace("2026-12-28", "2027-12-28"),
                SOLICITUD.replace("2026-12-28", "invalida"),
                SOLICITUD.replace("empleadoId=2&", "")}) {
            mvc.perform(get(URL + consulta)).andExpect(status().isBadRequest());
        }
        verifyNoInteractions(fuentes);
    }

    @Test
    void combinacionInexistenteODeOtroNegocioDevuelve404Generico() throws Exception {
        Connection c = mock(Connection.class);
        PreparedStatement p = mock(PreparedStatement.class);
        ResultSet r = mock(ResultSet.class);
        when(fuente.getConnection()).thenReturn(c);
        when(c.prepareStatement(anyString())).thenReturn(p);
        when(p.executeQuery()).thenReturn(r);
        mvc.perform(get(URL + SOLICITUD)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Oferta no disponible"));
        verify(c).close();
    }

    @Test
    void sinBaseDevuelve503() throws Exception {
        when(fuentes.getIfAvailable()).thenReturn(null);
        mvc.perform(get(URL + SOLICITUD)).andExpect(status().isServiceUnavailable());
    }

    @Test
    void agendaSinJornadaDevuelveListaVacia() throws Exception {
        Connection c = mock(Connection.class);
        PreparedStatement cabecera = mock(PreparedStatement.class), horarios = mock(PreparedStatement.class),
                intervalos = mock(PreparedStatement.class);
        ResultSet oferta = mock(ResultSet.class), jornada = mock(ResultSet.class), ocupados = mock(ResultSet.class);
        when(fuente.getConnection()).thenReturn(c);
        when(c.prepareStatement(anyString())).thenReturn(cabecera, horarios, intervalos);
        when(cabecera.executeQuery()).thenReturn(oferta);
        when(oferta.next()).thenReturn(true);
        when(oferta.getString(1)).thenReturn("America/Bogota");
        when(oferta.getInt(2)).thenReturn(30);
        when(horarios.executeQuery()).thenReturn(jornada);
        when(intervalos.executeQuery()).thenReturn(ocupados);
        mvc.perform(get(URL + SOLICITUD)).andExpect(status().isOk())
                .andExpect(jsonPath("$.iniciosUtc.length()").value(0));
    }

    @Test
    void errorDeSqlNoExponeDetalles() throws Exception {
        when(fuente.getConnection()).thenThrow(new SQLException("detalle privado"));
        mvc.perform(get(URL + SOLICITUD)).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("Agenda no disponible"));
    }
}
