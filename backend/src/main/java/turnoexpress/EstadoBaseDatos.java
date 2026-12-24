package turnoexpress;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import javax.sql.DataSource;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class EstadoBaseDatos {
    private final ObjectProvider<DataSource> fuentes;

    public EstadoBaseDatos(ObjectProvider<DataSource> fuentes) {
        this.fuentes = fuentes;
    }

    @GetMapping("/api/estado/base-datos")
    public ResponseEntity<Map<String, String>> estado() {
        DataSource fuente = fuentes.getIfAvailable();
        if (fuente == null)
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("baseDatos", "no configurada"));
        try (Connection conexion = fuente.getConnection()) {
            if (conexion.isValid(2))
                return ResponseEntity.ok(Map.of("baseDatos", "conectada"));
        } catch (SQLException error) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("baseDatos", "no disponible"));
        }
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("baseDatos", "no disponible"));
    }
}