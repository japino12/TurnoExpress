package turnoexpress;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ReservasController.class)
@Import(Seguridad.class)
class ReservasControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean Usuarios usuarios;
    @MockitoBean Reservas reservas;
    private static final String BASE="/api/mis-citas", CORREO="cliente@example.test";
    private static final String HORA="2026-12-28T14:00:00Z";
    private static final String SOLICITUD="{\"negocioId\":1,\"empleadoId\":2,\"servicioId\":3,\"inicioUtc\":\""+HORA+"\",\"precio\":0,\"clienteId\":999,\"estado\":\"cancelada\"}";
    private static Reservas.Cita cita(String estado) {
        return new Reservas.Cita(4,1,2,3,HORA,"2026-12-28T14:30:00Z",estado,new BigDecimal("25000.00"),"COP",30);
    }
    @Test void reservaUsaClienteDeSesionYPrecioDeServidor() throws Exception {
        mvc.perform(post(BASE).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(SOLICITUD)).andExpect(status().isUnauthorized());
        mvc.perform(post(BASE).with(user(CORREO).roles("CLIENTE")).contentType(MediaType.APPLICATION_JSON).content(SOLICITUD)).andExpect(status().isForbidden());
        verifyNoInteractions(reservas);
        when(reservas.crear(CORREO,1,2,3,Instant.parse(HORA))).thenReturn(cita("confirmada"));
        mvc.perform(post(BASE).with(user(CORREO).roles("CLIENTE")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(SOLICITUD))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.precio").value(25000)).andExpect(jsonPath("$.estado").value("confirmada"));
        verify(reservas).crear(CORREO,1,2,3,Instant.parse(HORA));
    }
    @Test void citaAjenaNoDisponibleYHorarioOcupadoConflicto() throws Exception {
        when(reservas.cancelar(CORREO,9)).thenThrow(new Catalogo.NoDisponible());
        mvc.perform(post(BASE+"/9/cancelar").with(user(CORREO).roles("CLIENTE")).with(csrf())).andExpect(status().isNotFound());
        when(reservas.crear(CORREO,1,2,3,Instant.parse(HORA))).thenThrow(new Reservas.Conflicto());
        mvc.perform(post(BASE).with(user(CORREO).roles("CLIENTE")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(SOLICITUD)).andExpect(status().isConflict());
    }
    @Test void consultaYCancelacionPropia() throws Exception {
        when(reservas.listarDetalle(CORREO,0)).thenReturn(List.of(new Reservas.CitaDetalle(cita("confirmada"),"Barbería de prueba","Corte","Profesional","America/Bogota")));
        when(reservas.cancelar(CORREO,4)).thenReturn(cita("cancelada"));
        mvc.perform(get(BASE).with(user(CORREO).roles("CLIENTE"))).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(4))
            .andExpect(jsonPath("$[0].servicio").value("Corte")).andExpect(jsonPath("$[0].negocio").value("Barbería de prueba"))
            .andExpect(jsonPath("$[0].profesional").value("Profesional")).andExpect(jsonPath("$[0].zonaHoraria").value("America/Bogota"))
            .andExpect(jsonPath("$[0].clienteId").doesNotExist());
        mvc.perform(post(BASE+"/4/cancelar").with(user(CORREO).roles("CLIENTE")).with(csrf())).andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("cancelada"));
    }
    @Test void fechaOIdentificadoresInvalidos() throws Exception {
        mvc.perform(post(BASE).with(user(CORREO).roles("CLIENTE")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(SOLICITUD.replace(HORA,"invalidaZ")))
                .andExpect(status().isBadRequest());
        mvc.perform(post(BASE).with(user(CORREO).roles("CLIENTE")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(SOLICITUD.replace("\"negocioId\":1","\"negocioId\":0")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(reservas);
    }
}
