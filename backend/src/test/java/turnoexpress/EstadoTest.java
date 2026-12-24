package turnoexpress;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsString;

@WebMvcTest(TurnoExpressApplication.class)
@Import(Seguridad.class)
class EstadoTest {
    @MockitoBean Usuarios usuarios;
    @Test
    void devuelveEstado(@Autowired MockMvc mvc) throws Exception {
        mvc.perform(get("/api/estado")).andExpect(status().isOk())
            .andExpect(jsonPath("$.estado").value("activo"));
    }

    @Test
    void reglasDeAgenda() {
        TurnoTest.main(new String[0]);
    }

    @Test
    void interfazPublicaSinAbrirRutasPrivadas(@Autowired MockMvc mvc) throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/index.html")).andExpect(status().isOk())
            .andExpect(content().string(containsString("TurnoExpress")))
            .andExpect(header().string("Content-Security-Policy",containsString("script-src 'self'")));
        mvc.perform(get("/turnoexpress.css")).andExpect(status().isOk());
        mvc.perform(get("/turnoexpress.js")).andExpect(status().isOk());
        mvc.perform(get("/api/mis-citas")).andExpect(status().isUnauthorized());
        mvc.perform(get("/application.properties")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/mis-citas")).andExpect(status().isForbidden());
    }
}
