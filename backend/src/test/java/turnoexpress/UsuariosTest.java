package turnoexpress;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsuariosTest {
    @Test
    @SuppressWarnings("unchecked")
    void registroSoloInsertaLosCamposPermitidosYGuardaHash() throws Exception {
        ObjectProvider<DataSource> fuentes = mock(ObjectProvider.class);
        DataSource fuente = mock(DataSource.class);
        Connection c = mock(Connection.class);
        PreparedStatement p = mock(PreparedStatement.class);
        PasswordEncoder claves = mock(PasswordEncoder.class);
        when(fuentes.getIfAvailable()).thenReturn(fuente);
        when(fuente.getConnection()).thenReturn(c);
        when(c.prepareStatement(anyString())).thenReturn(p);
        when(claves.encode("clave ficticia")).thenReturn("hash ficticio");
        new Usuarios(fuentes, claves).registrar("Prueba", "CLIENTE@example.test", "clave ficticia");
        verify(c).prepareStatement("INSERT INTO usuario (nombre, correo, clave_hash) VALUES (?, ?, ?)");
        verify(p).setString(1, "Prueba");
        verify(p).setString(2, "cliente@example.test");
        verify(p).setString(3, "hash ficticio");
        verify(p).executeUpdate();
    }

    @Test
    @SuppressWarnings("unchecked")
    void cuentaDesactivadaNoSeHabilitaNiAdquiereRolesGlobales() throws Exception {
        ObjectProvider<DataSource> fuentes = mock(ObjectProvider.class);
        DataSource fuente = mock(DataSource.class);
        Connection c = mock(Connection.class);
        PreparedStatement p = mock(PreparedStatement.class);
        ResultSet r = mock(ResultSet.class);
        when(fuentes.getIfAvailable()).thenReturn(fuente);
        when(fuente.getConnection()).thenReturn(c);
        when(c.prepareStatement(anyString())).thenReturn(p);
        when(p.executeQuery()).thenReturn(r);
        when(r.next()).thenReturn(true);
        when(r.getString(1)).thenReturn("cliente@example.test");
        when(r.getString(2)).thenReturn("hash ficticio");
        var usuario = new Usuarios(fuentes, mock(PasswordEncoder.class)).loadUserByUsername("CLIENTE@example.test");
        assertFalse(usuario.isEnabled());
        assertEquals(1, usuario.getAuthorities().size());
        assertEquals("ROLE_CLIENTE", usuario.getAuthorities().iterator().next().getAuthority());
        verify(p).setString(1, "cliente@example.test");
    }
}
