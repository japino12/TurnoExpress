package turnoexpress;

import java.math.BigDecimal;
import java.sql.*;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CatalogoTest {
    @Test @SuppressWarnings("unchecked")
    void deniegaEscrituraAntesDeConsultarServicioSiNoEsPropietario() throws Exception {
        ObjectProvider<DataSource> fuentes=mock(ObjectProvider.class);
        DataSource fuente=mock(DataSource.class); Connection c=mock(Connection.class);
        PreparedStatement p=mock(PreparedStatement.class); ResultSet r=mock(ResultSet.class);
        when(fuentes.getIfAvailable()).thenReturn(fuente); when(fuente.getConnection()).thenReturn(c);
        when(c.prepareStatement(anyString())).thenReturn(p); when(p.executeQuery()).thenReturn(r);
        var datos=new Catalogo.DatosServicio("Corte",30,BigDecimal.TEN,"COP",true);
        assertThrows(Catalogo.NoDisponible.class,()->new Catalogo(fuentes).modificarServicio("cliente@example.test",5,8,datos));
        verify(p).setString(1,"cliente@example.test"); verify(p).setString(2,"PROPIETARIO"); verify(p).setLong(3,5);
        verify(c,times(1)).prepareStatement(anyString()); verify(p,never()).executeUpdate(); verify(c).rollback(); verify(c,never()).commit();
    }
}
