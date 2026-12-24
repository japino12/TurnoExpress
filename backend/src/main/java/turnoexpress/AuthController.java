package turnoexpress;

import java.sql.SQLException;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private static final Pattern CORREO = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private final Usuarios usuarios;

    public AuthController(Usuarios usuarios) { this.usuarios = usuarios; }

    @GetMapping("/csrf")
    public ResponseEntity<?> csrf(CsrfToken token) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(Map.of("headerName", token.getHeaderName(), "token", token.getToken()));
    }

    @PostMapping("/registro")
    public ResponseEntity<?> registrar(@RequestBody Registro datos) {
        String nombre = datos.nombre() == null ? "" : datos.nombre().strip();
        String correo = Usuarios.correoNormalizado(datos.correo());
        String clave = datos.clave();
        if (nombre.isEmpty() || nombre.length() > 150 || correo.length() > 254 || !CORREO.matcher(correo).matches()
                || clave == null || clave.length() < 15 || clave.length() > 128) {
            return respuesta(HttpStatus.BAD_REQUEST, "Datos de registro invalidos");
        }
        try {
            usuarios.registrar(nombre, correo, clave);
            return respuesta(HttpStatus.ACCEPTED, "Solicitud recibida");
        } catch (SQLException e) {
            return respuesta(HttpStatus.SERVICE_UNAVAILABLE, "Registro no disponible");
        }
    }

    @GetMapping("/me")
    public ResponseEntity<?> perfil(Authentication auth) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(Map.of("correo", auth.getName(), "roles", auth.getAuthorities().stream()
                        .map(a -> a.getAuthority()).toList()));
    }

    private static ResponseEntity<?> respuesta(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).cacheControl(CacheControl.noStore()).body(Map.of("mensaje", mensaje));
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Registro(String nombre, String correo, String clave) {
        @Override public String toString() { return "Registro[datos privados]"; }
    }
}
