package turnoexpress;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import java.sql.Connection;
import java.sql.PreparedStatement;import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.LocalDateTime;import java.time.LocalTime;
import java.util.List;import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class DatosAgendaTest {
    @Test
    void calculaConDatosAisladosPorNegocio() throws Exception {
        DataSource fuente = mock(DataSource.class);
        Connection c = mock(Connection.class);
        PreparedStatement cabecera = mock(PreparedStatement.class);
        PreparedStatement horarios = mock(PreparedStatement.class);
        PreparedStatement intervalos = mock(PreparedStatement.class);
        ResultSet rc = mock(ResultSet.class), rh = mock(ResultSet.class), ri = mock(ResultSet.class);
        when(fuente.getConnection()).thenReturn(c);
        when(c.prepareStatement(anyString())).thenReturn(cabecera, horarios, intervalos);
        when(cabecera.executeQuery()).thenReturn(rc);
        when(horarios.executeQuery()).thenReturn(rh);
        when(intervalos.executeQuery()).thenReturn(ri);
        when(rc.next()).thenReturn(true);
        when(rc.getString(1)).thenReturn("America/Bogota");
        when(rc.getInt(2)).thenReturn(30);
        when(rh.next()).thenReturn(true, false);
        when(rh.getObject(1, LocalTime.class)).thenReturn(LocalTime.of(9, 0));
        when(rh.getObject(2, LocalTime.class)).thenReturn(LocalTime.of(10, 0));
        when(ri.next()).thenReturn(true, false);
        when(ri.getObject(1, LocalDateTime.class)).thenReturn(LocalDateTime.of(2026, 12, 28, 14, 30));
        when(ri.getObject(2, LocalDateTime.class)).thenReturn(LocalDateTime.of(2026, 12, 28, 15, 0));
        List<LocalDateTime> resultado = new DatosAgenda(fuente).calcular(1, 2, 3, LocalDate.of(2026, 12, 28), 30);
        assertEquals(List.of(LocalDateTime.of(2026, 12, 28, 14, 0)), resultado);
        verify(cabecera).setLong(1, 1);
        verify(cabecera).setLong(2, 2);
        verify(cabecera).setLong(3, 3);
        verify(intervalos).setLong(1, 1);
        verify(intervalos).setLong(5, 1);
        verify(intervalos).setLong(2, 2);
        verify(intervalos).setLong(6, 2);
        verify(c).rollback();
    }
}
