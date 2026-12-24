package turnoexpress;

import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DisponibilidadController {
    private static final Logger LOG = LoggerFactory.getLogger(DisponibilidadController.class);
    static final int PASO_MINUTOS = 15;
    static final int HORIZONTE_DIAS = 90;
    private final ObjectProvider<DataSource> fuentes;
    private final Clock reloj;

    @Autowired
    public DisponibilidadController(ObjectProvider<DataSource> fuentes) {
        this(fuentes, Clock.systemUTC());
    }

    DisponibilidadController(ObjectProvider<DataSource> fuentes, Clock reloj) {
        this.fuentes = fuentes;
        this.reloj = reloj;
    }

    // Consulta pública: no devuelve citas, datos de clientes ni motivos de bloqueo.
    @GetMapping("/api/disponibilidad")
    public ResponseEntity<?> consultar(
            @RequestParam("negocioId") long negocio,
            @RequestParam("empleadoId") long empleado,
            @RequestParam("servicioId") long servicio,
            @RequestParam("fecha") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        LocalDate hoyUtc = LocalDate.now(reloj);
        if (negocio <= 0 || empleado <= 0 || servicio <= 0
                || fecha.isBefore(hoyUtc.minusDays(1)) || fecha.isAfter(hoyUtc.plusDays(HORIZONTE_DIAS))) {
            return error(HttpStatus.BAD_REQUEST, "Parametros fuera del rango permitido");
        }
        DataSource fuente = fuentes.getIfAvailable();
        if (fuente == null) return error(HttpStatus.SERVICE_UNAVAILABLE, "Agenda no disponible");
        try {
            var ahora = reloj.instant();
            List<String> horas = new DatosAgenda(fuente).calcular(negocio, empleado, servicio, fecha, PASO_MINUTOS)
                    .stream().map(hora -> hora.toInstant(ZoneOffset.UTC))
                    .filter(hora -> hora.isAfter(ahora)).map(Object::toString).toList();
            return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                    .body(new DisponibilidadRespuesta(fecha.toString(), PASO_MINUTOS, horas));
        } catch (DatosAgenda.OfertaNoDisponible e) {
            return error(HttpStatus.NOT_FOUND, "Oferta no disponible");
        } catch (SQLException | java.time.DateTimeException | IllegalArgumentException e) {
            LOG.warn("No se pudo calcular la disponibilidad: {}", e.getClass().getSimpleName());
            return error(HttpStatus.SERVICE_UNAVAILABLE, "Agenda no disponible");
        }
    }

    private static ResponseEntity<Map<String, String>> error(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).cacheControl(CacheControl.noStore()).body(Map.of("error", mensaje));
    }

    public record DisponibilidadRespuesta(String fecha, int pasoMinutos, List<String> iniciosUtc) {}
}
