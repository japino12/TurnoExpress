package turnoexpress;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;

class EstadoBaseDatosTest {
    @Test
    void sinFuenteDevuelve503() {
        ObjectProvider<DataSource> fuentes = mock(ObjectProvider.class);
        var resultado = new EstadoBaseDatos(fuentes).estado();
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, resultado.getStatusCode());

    }

    @Test
    void conexionValidaDevuelve200YCierra() throws Exception {
        ObjectProvider<DataSource> fuentes = mock(ObjectProvider.class);
        DataSource fuente = mock(DataSource.class);
        Connection conexion = mock(Connection.class);
        when(fuentes.getIfAvailable()).thenReturn(fuente);
        when(fuente.getConnection()).thenReturn(conexion);
        when(conexion.isValid(2)).thenReturn(true);
        var resultado = new EstadoBaseDatos(fuentes).estado();
        assertEquals(HttpStatus.OK, resultado.getStatusCode());
        assertEquals("conectada", resultado.getBody().get("baseDatos"));
        verify(conexion).close();

    }

    @Test
    void errorSqlDevuelve503SinDetalles() throws Exception {
        ObjectProvider<DataSource> fuentes = mock(ObjectProvider.class);
        DataSource fuente = mock(DataSource.class);
        when(fuentes.getIfAvailable()).thenReturn(fuente);
        when(fuente.getConnection()).thenThrow(new SQLException("detalle privado"));
        var resultado = new EstadoBaseDatos(fuentes).estado();
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, resultado.getStatusCode());
        assertEquals("no disponible", resultado.getBody().get("baseDatos"));

    }
}