package turnoexpress;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.ZoneId;
import java.util.Currency;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class CatalogoController {
    private static final Logger LOG=LoggerFactory.getLogger(CatalogoController.class);
    private static final BigDecimal MAX_PRECIO=new BigDecimal("99999999.99");
    private final Catalogo catalogo;
    public CatalogoController(Catalogo catalogo) { this.catalogo=catalogo; }

    public record NuevoNegocio(String nombre,String zonaHoraria) {}
    public record ServicioEntrada(String nombre,Integer duracionMinutos,BigDecimal precio,String moneda,Boolean activo) {}

    @GetMapping("/negocios")
    public ResponseEntity<?> negocios(@RequestParam(defaultValue="0") long despuesDe) throws SQLException {
        cursor(despuesDe); return respuesta(HttpStatus.OK,catalogo.negociosPublicos(despuesDe));
    }

    @GetMapping("/negocios/{negocioId}/servicios")
    public ResponseEntity<?> servicios(@PathVariable long negocioId,@RequestParam(defaultValue="0") long despuesDe) throws SQLException {
        id(negocioId); cursor(despuesDe); return respuesta(HttpStatus.OK,catalogo.serviciosPublicos(negocioId,despuesDe));
    }

    @GetMapping("/mis-negocios")
    public ResponseEntity<?> misNegocios(Authentication auth,@RequestParam(defaultValue="0") long despuesDe) throws SQLException {
        cursor(despuesDe); return respuesta(HttpStatus.OK,catalogo.misNegocios(auth.getName(),despuesDe));
    }

    @PostMapping("/mis-negocios")
    public ResponseEntity<?> crearNegocio(Authentication auth,@RequestBody NuevoNegocio entrada) throws SQLException {
        String nombre=nombre(entrada.nombre());
        String zona=entrada.zonaHoraria();
        if(zona==null || zona.length()>64 || !ZoneId.getAvailableZoneIds().contains(zona)) throw new IllegalArgumentException();
        return respuesta(HttpStatus.CREATED,catalogo.crearNegocio(auth.getName(),nombre,zona));
    }

    @GetMapping("/mis-negocios/{negocioId}/servicios")
    public ResponseEntity<?> misServicios(Authentication auth,@PathVariable long negocioId,@RequestParam(defaultValue="0") long despuesDe) throws SQLException {
        id(negocioId); cursor(despuesDe); return respuesta(HttpStatus.OK,catalogo.misServicios(auth.getName(),negocioId,despuesDe));
    }

    @PostMapping("/mis-negocios/{negocioId}/servicios")
    public ResponseEntity<?> crearServicio(Authentication auth,@PathVariable long negocioId,@RequestBody ServicioEntrada entrada) throws SQLException {
        id(negocioId); return respuesta(HttpStatus.CREATED,catalogo.crearServicio(auth.getName(),negocioId,datos(entrada,true)));
    }

    @PutMapping("/mis-negocios/{negocioId}/servicios/{servicioId}")
    public ResponseEntity<?> modificarServicio(Authentication auth,@PathVariable long negocioId,@PathVariable long servicioId,@RequestBody ServicioEntrada entrada) throws SQLException {
        id(negocioId); id(servicioId);
        return respuesta(HttpStatus.OK,catalogo.modificarServicio(auth.getName(),negocioId,servicioId,datos(entrada,false)));
    }

    private static Catalogo.DatosServicio datos(ServicioEntrada e,boolean nuevo) {
        String nombre=nombre(e.nombre());
        BigDecimal precio=e.precio(); Integer minutos=e.duracionMinutos(); String moneda=e.moneda();
        if(minutos==null || minutos<1 || minutos>720 || precio==null || precio.scale()>2 || precio.scale() < -8
                || precio.signum()<0 || precio.compareTo(MAX_PRECIO)>0 || moneda==null || !moneda.matches("[A-Z]{3}")
                || (!nuevo && e.activo()==null)) throw new IllegalArgumentException();
        Currency divisa=Currency.getInstance(moneda);
        int decimales=divisa.getDefaultFractionDigits();
        if(decimales<0 || decimales>2 || precio.stripTrailingZeros().scale()>decimales) throw new IllegalArgumentException();
        return new Catalogo.DatosServicio(nombre,minutos,precio.setScale(2),moneda,nuevo || e.activo());
    }

    private static String nombre(String valor) {
        if(valor==null) throw new IllegalArgumentException();
        String nombre=valor.strip();
        if(nombre.isEmpty() || nombre.length()>150 || nombre.codePoints().anyMatch(Character::isISOControl)) throw new IllegalArgumentException();
        return nombre;
    }
    private static void id(long id) { if(id<=0) throw new IllegalArgumentException(); }
    private static void cursor(long id) { if(id<0) throw new IllegalArgumentException(); }
    private static ResponseEntity<?> respuesta(HttpStatus estado,Object cuerpo) {
        return ResponseEntity.status(estado).cacheControl(CacheControl.noStore()).body(cuerpo);
    }
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<?> invalido() { return respuesta(HttpStatus.BAD_REQUEST,Map.of("error","Datos invalidos")); }
    @ExceptionHandler(Catalogo.NoDisponible.class)
    ResponseEntity<?> noDisponible() { return respuesta(HttpStatus.NOT_FOUND,Map.of("error","Recurso no disponible")); }
    @ExceptionHandler(SQLException.class)
    ResponseEntity<?> errorSql() {
        LOG.warn("Operacion de catalogo no disponible");
        return respuesta(HttpStatus.SERVICE_UNAVAILABLE,Map.of("error","Catalogo no disponible"));
    }
}
