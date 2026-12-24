package turnoexpress;

import java.sql.SQLException;
import java.util.Locale;
import javax.sql.DataSource;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class Usuarios implements UserDetailsService {
    private final ObjectProvider<DataSource> fuentes;
    private final PasswordEncoder claves;

    public Usuarios(ObjectProvider<DataSource> fuentes, PasswordEncoder claves) {
        this.fuentes = fuentes;
        this.claves = claves;
    }

    static String correoNormalizado(String correo) {
        return correo == null ? "" : correo.strip().toLowerCase(Locale.ROOT);
    }

    @Override
    public UserDetails loadUserByUsername(String correo) {
        DataSource fuente = fuentes.getIfAvailable();
        if (fuente == null) throw new InternalAuthenticationServiceException("Autenticacion no disponible");
        try (var c = fuente.getConnection(); var p = c.prepareStatement(
                "SELECT correo, clave_hash, activo FROM usuario WHERE correo=?")) {
            p.setString(1, correoNormalizado(correo));
            try (var r = p.executeQuery()) {
                if (!r.next()) throw new UsernameNotFoundException("Credenciales invalidas");
                // Todas las cuentas son clientes de la plataforma. Los roles de negocios se evaluan por membresia.
                return User.withUsername(r.getString(1)).password(r.getString(2)).roles("CLIENTE")
                        .disabled(!r.getBoolean(3)).build();
            }
        } catch (SQLException e) {
            throw new InternalAuthenticationServiceException("Autenticacion no disponible");
        }
    }

    public void registrar(String nombre, String correo, String clave) throws SQLException {
        DataSource fuente = fuentes.getIfAvailable();
        if (fuente == null) throw new SQLException("Autenticacion no disponible");
        String hash = claves.encode(clave);
        try (var c = fuente.getConnection(); var p = c.prepareStatement(
                "INSERT INTO usuario (nombre, correo, clave_hash) VALUES (?, ?, ?)")) {
            p.setString(1, nombre);
            p.setString(2, correoNormalizado(correo));
            p.setString(3, hash);
            p.executeUpdate();
        } catch (SQLException e) {
            // MariaDB/MySQL: la restriccion UNIQUE decide incluso ante registros simultaneos.
            if (e.getErrorCode() != 1062 || !"23000".equals(e.getSQLState())) throw e;
        }
    }
}
