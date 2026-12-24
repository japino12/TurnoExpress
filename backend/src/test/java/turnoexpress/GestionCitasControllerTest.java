package turnoexpress;

import java.time.LocalDate;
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
import static turnoexpress.GestionCitas.Estado.*;

@WebMvcTest(GestionCitasController.class)
@Import(Seguridad.class)
class GestionCitasControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean Usuarios usuarios;
    @MockitoBean GestionCitas gestion;
    static final String BASE="/api/mis-negocios/1/citas", CAMBIO=BASE+"/4/estado", CORREO="dueno@example.test";
    static final String CUERPO="{\"estado\":\"cancelada\"}";
    @Test void exigeSesionYCsrf() throws Exception {
        mvc.perform(get(BASE)).andExpect(status().isUnauthorized());
        mvc.perform(patch(CAMBIO).with(user(CORREO).roles("CLIENTE")).contentType(MediaType.APPLICATION_JSON).content(CUERPO)).andExpect(status().isForbidden());
        verifyNoInteractions(gestion);
    }
    @Test void listaPorFiltrosConUsuarioDeSesion() throws Exception {
        var fecha=LocalDate.of(2026,12,28);
        var vista=new GestionCitas.Vista(GestionCitasTest.cita("confirmada"),"Cliente","Profesional","Corte");
        when(gestion.listar(CORREO,1,fecha,null,2L,confirmada,0)).thenReturn(new GestionCitas.Pagina(fecha,fecha,"America/Bogota",List.of(vista),null));
        mvc.perform(get(BASE).with(user(CORREO).roles("CLIENTE")).param("desde",fecha.toString()).param("empleadoId","2").param("estado","confirmada"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.citas[0].cliente").value("Cliente")).andExpect(header().string("Cache-Control","no-store"));
        verify(gestion).listar(CORREO,1,fecha,null,2L,confirmada,0);
    }
    @Test void rechazaAccesoAjenoYTransicionInvalida() throws Exception {
        when(gestion.listar(CORREO,1,null,null,null,null,0)).thenThrow(new Catalogo.NoDisponible());
        mvc.perform(get(BASE).with(user(CORREO).roles("CLIENTE"))).andExpect(status().isNotFound());
        when(gestion.cambiar(CORREO,1,4,cancelada)).thenThrow(new Reservas.Conflicto());
        mvc.perform(patch(CAMBIO).with(user(CORREO).roles("CLIENTE")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(CUERPO)).andExpect(status().isConflict());
    }
    @Test void actualizaSoloEstadoYRechazaReactivacion() throws Exception {
        var vista=new GestionCitas.Vista(GestionCitasTest.cita("cancelada"),"Cliente","Profesional","Corte");
        when(gestion.cambiar(CORREO,1,4,cancelada)).thenReturn(vista);
        mvc.perform(patch(CAMBIO).with(user(CORREO).roles("CLIENTE")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"cancelada\",\"precio\":0}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.cita.precio").value(25000));
        mvc.perform(patch(CAMBIO).with(user(CORREO).roles("CLIENTE")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"confirmada\"}"))
                .andExpect(status().isBadRequest());
        verify(gestion).cambiar(CORREO,1,4,cancelada);
        verifyNoMoreInteractions(gestion);
    }
}
