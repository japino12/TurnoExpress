package turnoexpress;

import java.util.List;
import java.time.LocalTime;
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

@WebMvcTest(EquipoController.class)
@Import(Seguridad.class)
class EquipoControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean Usuarios usuarios;
    @MockitoBean Equipo equipo;
    static final String CORREO="propietario@example.test";
    static final String BASE="/api/mis-negocios/1/empleados";
    static final String HORARIO="{\"tramos\":[{\"inicio\":\"09:00\",\"fin\":\"12:00\"}]}";
    @Test void altaPropiaRequiereSesionYCsrF() throws Exception {
        mvc.perform(post(BASE+"/yo").with(csrf())).andExpect(status().isUnauthorized());
        mvc.perform(post(BASE+"/yo").with(user(CORREO).roles("CLIENTE"))).andExpect(status().isForbidden());
        when(equipo.incorporarme(CORREO,1)).thenReturn(new Equipo.Empleado(2,"Prueba",true));
        mvc.perform(post(BASE+"/yo").with(user(CORREO).roles("CLIENTE")).with(csrf())).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(2));
        verify(equipo).incorporarme(CORREO,1);
    }
    @Test void horarioInvalidoNoLlegaAlServicio() throws Exception {
        mvc.perform(put(BASE+"/2/horarios/9").with(user(CORREO).roles("CLIENTE")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(HORARIO)).andExpect(status().isBadRequest());
        verifyNoInteractions(equipo);
    }
    @Test void permisoAjenoYCitasProtegidas() throws Exception {
        when(equipo.asignar(CORREO,1,2,3,true)).thenThrow(new Catalogo.NoDisponible());
        mvc.perform(put(BASE+"/2/servicios/3").with(user(CORREO).roles("CLIENTE")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"activo\":true}"))
            .andExpect(status().isNotFound());
        when(equipo.reemplazarHorario(eq(CORREO),eq(1L),eq(2L),eq(1),anyList())).thenThrow(new Equipo.CitasPendientes());
        mvc.perform(put(BASE+"/2/horarios/1").with(user(CORREO).roles("CLIENTE")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(HORARIO)).andExpect(status().isConflict());
    }
    @Test void visitanteConsultaProfesionalesDelServicio() throws Exception {
        when(equipo.publicos(1,3,0)).thenReturn(List.of(new Equipo.Empleado(2,"Prueba",true)));
        mvc.perform(get("/api/negocios/1/servicios/3/empleados")).andExpect(status().isOk()).andExpect(jsonPath("$[0].nombre").value("Prueba"));
    }
    @Test void contratoDeHorariosYAsignacionesParaInterfaz() throws Exception {
        var tramo=new Equipo.Tramo(LocalTime.of(9,0),LocalTime.of(12,0));
        when(equipo.reemplazarHorario(CORREO,1,2,1,List.of(tramo))).thenReturn(List.of(tramo));
        when(equipo.horarios(CORREO,1,2)).thenReturn(List.of(new Equipo.Horario(1,tramo.inicio(),tramo.fin())));
        when(equipo.asignaciones(CORREO,1,2,0)).thenReturn(List.of(new Equipo.Asignacion(3,true)));
        mvc.perform(put(BASE+"/2/horarios/1").with(user(CORREO).roles("CLIENTE")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(HORARIO))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].inicio").value("09:00:00")).andExpect(jsonPath("$[0].fin").value("12:00:00"));
        mvc.perform(get(BASE+"/2/horarios").with(user(CORREO).roles("CLIENTE")))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].dia").value(1)).andExpect(jsonPath("$[0].inicio").value("09:00:00"));
        mvc.perform(get(BASE+"/2/servicios").with(user(CORREO).roles("CLIENTE")))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].servicioId").value(3)).andExpect(jsonPath("$[0].activo").value(true));
    }
}
