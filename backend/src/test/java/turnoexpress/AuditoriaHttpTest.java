package turnoexpress;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import static org.junit.jupiter.api.Assertions.*;

class AuditoriaHttpTest {
    @Test void registraResultadoSinDatosIntroducidos() throws Exception {
        var logger=(Logger)LoggerFactory.getLogger("turnoexpress.auditoria");
        var appender=new ListAppender<ILoggingEvent>();appender.start();logger.addAppender(appender);
        try {
            var req=new MockHttpServletRequest("POST","/api/auth/login");req.setServletPath("/api/auth/login");
            req.addParameter("correo","persona@example.test");req.addParameter("clave","clave-ficticia-de-prueba");
            req.setQueryString("dato=valor-privado");req.addHeader("Authorization","token-ficticio");
            var res=new MockHttpServletResponse();
            new AuditoriaHttp().doFilter(req,res,(r,s)->res.setStatus(401));
            assertEquals(1,appender.list.size());
            assertEquals("evento=inicio_sesion estado=401",appender.list.getFirst().getFormattedMessage());
        } finally { logger.detachAppender(appender);appender.stop(); }
    }
    @Test void clasificaRutasSinIncluirIdentificadores() {
        assertEquals("administracion",AuditoriaHttp.evento("GET","/admin/privado"));
        assertEquals("cancelar_cita",AuditoriaHttp.evento("POST","/api/mis-citas/912/cancelar"));
        assertEquals("gestion_negocio",AuditoriaHttp.evento("PATCH","/api/mis-negocios/1/citas/2/estado"));
        assertNull(AuditoriaHttp.evento("GET","/turnoexpress.css"));
    }
}
