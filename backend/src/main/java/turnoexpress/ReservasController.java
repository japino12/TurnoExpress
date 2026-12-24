package turnoexpress;

import java.sql.SQLException;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/mis-citas")
public class ReservasController {
    private static final Logger LOG=LoggerFactory.getLogger(ReservasController.class);
    private final Reservas reservas;
    public ReservasController(Reservas reservas) { this.reservas=reservas; }
    public record Solicitud(Long negocioId,Long empleadoId,Long servicioId,String inicioUtc) {}

    @PostMapping
    public ResponseEntity<?> crear(Authentication auth,@RequestBody Solicitud s) throws SQLException {
        if(s.negocioId()==null || s.negocioId()<=0 || s.empleadoId()==null || s.empleadoId()<=0 || s.servicioId()==null || s.servicioId()<=0
                || s.inicioUtc()==null || s.inicioUtc().length()>35 || !s.inicioUtc().endsWith("Z")) throw new IllegalArgumentException();
        return respuesta(HttpStatus.CREATED,reservas.crear(auth.getName(),s.negocioId(),s.empleadoId(),s.servicioId(),Instant.parse(s.inicioUtc())));
    }
    @GetMapping
    public ResponseEntity<?> listar(Authentication auth,@RequestParam(defaultValue="0") long despuesDe) throws SQLException {
        if(despuesDe<0) throw new IllegalArgumentException();
        return respuesta(HttpStatus.OK,reservas.listarDetalle(auth.getName(),despuesDe));
    }
    @PostMapping("/{citaId}/cancelar")
    public ResponseEntity<?> cancelar(Authentication auth,@PathVariable long citaId) throws SQLException {
        if(citaId<=0) throw new IllegalArgumentException();
        return respuesta(HttpStatus.OK,reservas.cancelar(auth.getName(),citaId));
    }
    private static ResponseEntity<?> respuesta(HttpStatus estado,Object cuerpo) { return ResponseEntity.status(estado).cacheControl(CacheControl.noStore()).body(cuerpo); }
    @ExceptionHandler({IllegalArgumentException.class,DateTimeException.class})
    ResponseEntity<?> invalido() { return respuesta(HttpStatus.BAD_REQUEST,Map.of("error","Datos invalidos")); }
    @ExceptionHandler(Catalogo.NoDisponible.class)
    ResponseEntity<?> noDisponible() { return respuesta(HttpStatus.NOT_FOUND,Map.of("error","Recurso no disponible")); }
    @ExceptionHandler(Reservas.Conflicto.class)
    ResponseEntity<?> conflicto() { return respuesta(HttpStatus.CONFLICT,Map.of("error","El horario o la cita ya no permite esta operacion")); }
    @ExceptionHandler(SQLException.class)
    ResponseEntity<?> falloSql() { LOG.warn("Operacion de reserva no disponible"); return respuesta(HttpStatus.SERVICE_UNAVAILABLE,Map.of("error","Reservas no disponibles")); }
}
