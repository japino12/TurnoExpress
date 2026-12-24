package turnoexpress;

import java.sql.SQLException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/mis-negocios/{negocioId}/citas")
public class GestionCitasController {
    private static final Logger LOG=LoggerFactory.getLogger(GestionCitasController.class);
    private final GestionCitas gestion;
    public GestionCitasController(GestionCitas gestion) { this.gestion=gestion; }
    public record Cambio(GestionCitas.Estado estado) {}

    @GetMapping
    public ResponseEntity<?> listar(Authentication auth,@PathVariable long negocioId,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required=false) Long empleadoId,@RequestParam(required=false) GestionCitas.Estado estado,
            @RequestParam(defaultValue="0") long despuesDe) throws SQLException {
        return respuesta(HttpStatus.OK,gestion.listar(auth.getName(),negocioId,desde,hasta,empleadoId,estado,despuesDe));
    }

    @PatchMapping("/{citaId}/estado")
    public ResponseEntity<?> actualizar(Authentication auth,@PathVariable long negocioId,@PathVariable long citaId,@RequestBody Cambio cambio) throws SQLException {
        if(negocioId<=0 || citaId<=0 || cambio.estado()==null || cambio.estado()==GestionCitas.Estado.confirmada) throw new IllegalArgumentException();
        var vista=gestion.cambiar(auth.getName(),negocioId,citaId,cambio.estado());
        LOG.info("Gestion de cita: negocio={} cita={} estado={}",negocioId,citaId,vista.cita().estado());
        return respuesta(HttpStatus.OK,vista);
    }
    private static ResponseEntity<?> respuesta(HttpStatus estado,Object cuerpo) { return ResponseEntity.status(estado).cacheControl(CacheControl.noStore()).body(cuerpo); }
    @ExceptionHandler({IllegalArgumentException.class,DateTimeException.class})
    ResponseEntity<?> invalido() { return respuesta(HttpStatus.BAD_REQUEST,Map.of("error","Datos invalidos")); }
    @ExceptionHandler(Catalogo.NoDisponible.class)
    ResponseEntity<?> noDisponible() { return respuesta(HttpStatus.NOT_FOUND,Map.of("error","Recurso no disponible")); }
    @ExceptionHandler(Reservas.Conflicto.class)
    ResponseEntity<?> conflicto() { return respuesta(HttpStatus.CONFLICT,Map.of("error","La cita no permite este cambio de estado")); }
    @ExceptionHandler(SQLException.class)
    ResponseEntity<?> errorSql() { LOG.warn("Gestion de citas no disponible"); return respuesta(HttpStatus.SERVICE_UNAVAILABLE,Map.of("error","Citas no disponibles")); }
}
