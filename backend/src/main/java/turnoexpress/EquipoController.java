package turnoexpress;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class EquipoController {
    private final Equipo equipo;
    public EquipoController(Equipo equipo) { this.equipo=equipo; }
    public record EstadoAsignacion(Boolean activo) {}
    public record Jornada(List<Equipo.Tramo> tramos) {}

    @PostMapping("/mis-negocios/{negocioId}/empleados/yo")
    public ResponseEntity<?> incorporarme(Authentication auth,@PathVariable long negocioId) throws SQLException {
        id(negocioId); return respuesta(HttpStatus.OK,equipo.incorporarme(auth.getName(),negocioId));
    }

    @GetMapping("/mis-negocios/{negocioId}/empleados")
    public ResponseEntity<?> empleados(Authentication auth,@PathVariable long negocioId,@RequestParam(defaultValue="0") long despuesDe) throws SQLException {
        id(negocioId); cursor(despuesDe); return respuesta(HttpStatus.OK,equipo.listar(auth.getName(),negocioId,despuesDe));
    }

    @GetMapping("/negocios/{negocioId}/servicios/{servicioId}/empleados")
    public ResponseEntity<?> publicos(@PathVariable long negocioId,@PathVariable long servicioId,@RequestParam(defaultValue="0") long despuesDe) throws SQLException {
        id(negocioId); id(servicioId); cursor(despuesDe); return respuesta(HttpStatus.OK,equipo.publicos(negocioId,servicioId,despuesDe));
    }

    @PutMapping("/mis-negocios/{negocioId}/empleados/{empleadoId}/servicios/{servicioId}")
    public ResponseEntity<?> asignar(Authentication auth,@PathVariable long negocioId,@PathVariable long empleadoId,@PathVariable long servicioId,@RequestBody EstadoAsignacion estado) throws SQLException {
        id(negocioId); id(empleadoId); id(servicioId);
        if(estado.activo()==null) throw new IllegalArgumentException();
        return respuesta(HttpStatus.OK,equipo.asignar(auth.getName(),negocioId,empleadoId,servicioId,estado.activo()));
    }

    @GetMapping("/mis-negocios/{negocioId}/empleados/{empleadoId}/servicios")
    public ResponseEntity<?> asignaciones(Authentication auth,@PathVariable long negocioId,@PathVariable long empleadoId,@RequestParam(defaultValue="0") long despuesDe) throws SQLException {
        id(negocioId); id(empleadoId); cursor(despuesDe); return respuesta(HttpStatus.OK,equipo.asignaciones(auth.getName(),negocioId,empleadoId,despuesDe));
    }

    @PutMapping("/mis-negocios/{negocioId}/empleados/{empleadoId}/horarios/{dia}")
    public ResponseEntity<?> reemplazar(Authentication auth,@PathVariable long negocioId,@PathVariable long empleadoId,@PathVariable int dia,@RequestBody Jornada jornada) throws SQLException {
        id(negocioId); id(empleadoId); var tramos=Equipo.tramosValidos(dia,jornada.tramos());
        return respuesta(HttpStatus.OK,equipo.reemplazarHorario(auth.getName(),negocioId,empleadoId,dia,tramos));
    }

    @GetMapping("/mis-negocios/{negocioId}/empleados/{empleadoId}/horarios")
    public ResponseEntity<?> horarios(Authentication auth,@PathVariable long negocioId,@PathVariable long empleadoId) throws SQLException {
        id(negocioId); id(empleadoId); return respuesta(HttpStatus.OK,equipo.horarios(auth.getName(),negocioId,empleadoId));
    }

    private static void id(long id) { if(id<=0) throw new IllegalArgumentException(); }
    private static void cursor(long id) { if(id<0) throw new IllegalArgumentException(); }
    private static ResponseEntity<?> respuesta(HttpStatus estado,Object cuerpo) { return ResponseEntity.status(estado).cacheControl(CacheControl.noStore()).body(cuerpo); }
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<?> invalido() { return respuesta(HttpStatus.BAD_REQUEST,Map.of("error","Datos invalidos")); }
    @ExceptionHandler(Catalogo.NoDisponible.class)
    ResponseEntity<?> noDisponible() { return respuesta(HttpStatus.NOT_FOUND,Map.of("error","Recurso no disponible")); }
    @ExceptionHandler(Equipo.CitasPendientes.class)
    ResponseEntity<?> conflicto() { return respuesta(HttpStatus.CONFLICT,Map.of("error","Hay citas futuras que deben conservarse")); }
    @ExceptionHandler(SQLException.class)
    ResponseEntity<?> errorSql() { return respuesta(HttpStatus.SERVICE_UNAVAILABLE,Map.of("error","Equipo no disponible")); }
}
