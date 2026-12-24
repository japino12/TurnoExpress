package turnoexpress;

import java.io.IOException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;

/** Registra resultados de rutas sensibles sin cuerpos, cabeceras, correos ni parametros. */
final class AuditoriaHttp extends OncePerRequestFilter {
    private static final Logger LOG=LoggerFactory.getLogger("turnoexpress.auditoria");

    static String evento(String metodo,String ruta) {
        if("POST".equals(metodo)) {
            if(ruta.equals("/api/auth/login")) return "inicio_sesion";
            if(ruta.equals("/api/auth/registro")) return "registro";
            if(ruta.equals("/api/auth/logout")) return "cierre_sesion";
            if(ruta.equals("/api/mis-citas")) return "crear_cita";
            if(ruta.matches("/api/mis-citas/[0-9]+/cancelar")) return "cancelar_cita";
        }
        if(ruta.equals("/admin")||ruta.startsWith("/admin/")||ruta.equals("/api/admin")||ruta.startsWith("/api/admin/")) return "administracion";
        if(ruta.equals("/api/mis-citas")||ruta.startsWith("/api/mis-citas/")) return "citas_privadas";
        if(ruta.equals("/api/mis-negocios")||ruta.startsWith("/api/mis-negocios/")) return "gestion_negocio";
        if(ruta.equals("/api/auth/me")) return "perfil";
        return null;
    }

    @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain) throws ServletException,IOException {
        String ruta=req.getServletPath();if(ruta.isEmpty())ruta=req.getRequestURI().substring(req.getContextPath().length());
        String evento=evento(req.getMethod(),ruta);boolean fallo=false;
        try { chain.doFilter(req,res); }
        catch(ServletException|IOException|RuntimeException e) { fallo=true;throw e; }
        finally {
            if(evento!=null) {
                int estado=fallo?500:res.getStatus();
                if(estado>=400)LOG.warn("evento={} estado={}",evento,estado);
                else LOG.info("evento={} estado={}",evento,estado);
            }
        }
    }
}
