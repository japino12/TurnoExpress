package turnoexpress;

import java.math.BigDecimal;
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

@WebMvcTest(CatalogoController.class)
@Import(Seguridad.class)
class CatalogoControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean Usuarios usuarios;
    @MockitoBean Catalogo catalogo;
    static final String CORREO="dueno@example.test";
    static final String NEGOCIO="{\"nombre\":\"Ejemplo\",\"zonaHoraria\":\"America/Bogota\",\"usuarioId\":999}";
    static final String SERVICIO="{\"nombre\":\"Corte\",\"duracionMinutos\":30,\"precio\":25000,\"moneda\":\"COP\",\"negocioId\":999}";

    @Test void catalogoPublicoSinSesion() throws Exception {
        when(catalogo.negociosPublicos(0)).thenReturn(List.of(new Catalogo.Negocio(1,"Ejemplo","America/Bogota")));
        mvc.perform(get("/api/negocios")).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(1));
        mvc.perform(get("/api/negocios/1/servicios")).andExpect(status().isOk());
    }
    @Test void negocioUsaIdentidadAutenticadaYNecesitaCsrf() throws Exception {
        mvc.perform(post("/api/mis-negocios").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(NEGOCIO)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/mis-negocios").with(user(CORREO).roles("CLIENTE")).contentType(MediaType.APPLICATION_JSON).content(NEGOCIO)).andExpect(status().isForbidden());
        verifyNoInteractions(catalogo);
        when(catalogo.crearNegocio(CORREO,"Ejemplo","America/Bogota")).thenReturn(new Catalogo.Negocio(7,"Ejemplo","America/Bogota"));
        mvc.perform(post("/api/mis-negocios").with(user(CORREO).roles("CLIENTE")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(NEGOCIO))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(7));
        verify(catalogo).crearNegocio(CORREO,"Ejemplo","America/Bogota");
    }
    @Test void noPuedeCambiarServicioDeOtroNegocio() throws Exception {
        when(catalogo.modificarServicio(eq(CORREO),eq(1L),eq(9L),any())).thenThrow(new Catalogo.NoDisponible());
        mvc.perform(put("/api/mis-negocios/1/servicios/9").with(user(CORREO).roles("CLIENTE")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(SERVICIO.replace("\"negocioId\":999","\"activo\":true")))
                .andExpect(status().isNotFound());
    }
    @Test void validaPrecioDuracionYNegocio() throws Exception {
        for(String invalido:List.of(SERVICIO.replace("25000","-1"),SERVICIO.replace("25000","1.234"),SERVICIO.replace("30,","0,"))) {
            mvc.perform(post("/api/mis-negocios/1/servicios").with(user(CORREO).roles("CLIENTE")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(invalido))
                .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(catalogo);
    }
    @Test void servicioSeAsociaAlNegocioDeLaRuta() throws Exception {
        var datos=new Catalogo.DatosServicio("Corte",30,new BigDecimal("25000.00"),"COP",true);
        when(catalogo.crearServicio(CORREO,1,datos)).thenReturn(new Catalogo.Servicio(5,1,"Corte",30,datos.precio(),datos.moneda(),true));
        mvc.perform(post("/api/mis-negocios/1/servicios").with(user(CORREO).roles("CLIENTE")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(SERVICIO))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.negocioId").value(1));
        verify(catalogo).crearServicio(CORREO,1,datos);
    }
}
