package turnoexpress;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

/** Limite local por IP, con memoria acotada. No confia en cabeceras de proxy. */
final class LimiteAutenticacion extends OncePerRequestFilter {
    private static final long VENTANA_MS = 60_000;
    private static final int MAX_IP = 4096;
    private final Map<String, Ventana> ventanas = new HashMap<>();
    private final Map<String, Ventana> cuentas = new HashMap<>();
    private record Ventana(long inicio, int intentos) {}

    synchronized boolean permite(String ip, String ruta, long ahora) {
        ventanas.values().removeIf(v -> ahora - v.inicio() >= VENTANA_MS);
        String llave = ip + "|" + ruta;
        Ventana v = ventanas.get(llave);
        int max = ruta.endsWith("registro") ? 5 : 10;
        if (v == null) {
            if (ventanas.size() >= MAX_IP) return false;
            ventanas.put(llave, new Ventana(ahora, 1));
            return true;
        }
        if (v.intentos() >= max) return false;
        ventanas.put(llave, new Ventana(v.inicio(), v.intentos() + 1));
        return true;
    }

    synchronized boolean permiteCuenta(String correo,long ahora) {
        cuentas.values().removeIf(v -> ahora-v.inicio()>=VENTANA_MS);
        String llave=Usuarios.correoNormalizado(correo);
        if(llave.isEmpty() || llave.length()>254) return false;
        Ventana v=cuentas.get(llave);
        if(v==null) {
            if(cuentas.size()>=MAX_IP) return false;
            cuentas.put(llave,new Ventana(ahora,1)); return true;
        }
        if(v.intentos()>=20) return false;
        cuentas.put(llave,new Ventana(v.inicio(),v.intentos()+1)); return true;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String ruta = req.getServletPath();
        if (ruta.isEmpty()) ruta = req.getRequestURI().substring(req.getContextPath().length());
        if ("POST".equals(req.getMethod()) && (ruta.equals("/api/auth/login") || ruta.equals("/api/auth/registro"))) {
            long ahora=System.currentTimeMillis();
            if(!permite(req.getRemoteAddr(),ruta,ahora)) { limitado(res); return; }
            if(ruta.equals("/api/auth/login")) {
                String correo=req.getParameter("correo"),clave=req.getParameter("clave");
                if(correo==null || correo.isBlank() || correo.length()>254 || clave==null || clave.isEmpty() || clave.length()>128) {
                    res.setStatus(401);res.setHeader("Cache-Control","no-store");return;
                }
                if(!permiteCuenta(correo,ahora)) { limitado(res);return; }
            }
        }
        chain.doFilter(req, res);
    }
    private static void limitado(HttpServletResponse res) {
        res.setStatus(429);res.setHeader("Retry-After","60");res.setHeader("Cache-Control","no-store");
    }
}
