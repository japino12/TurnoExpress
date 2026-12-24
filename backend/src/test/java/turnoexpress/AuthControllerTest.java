package turnoexpress;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@Import(Seguridad.class)
class AuthControllerTest {
    @Autowired MockMvc mvc;
    @Autowired PasswordEncoder claves;
    @MockitoBean Usuarios usuarios;

    private static final String CORREO = "cliente@example.test";
    private static final String CLAVE = "clave de prueba ficticia 123";

    @Test
    void perfilRequiereSesionYAdminSeDeniega() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/admin").with(user(CORREO).roles("CLIENTE"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/usuarios").with(user(CORREO).roles("ADMIN"))).andExpect(status().isForbidden());
    }

    @Test
    void registroIgnoraPrivilegiosYRequiereCsrf() throws Exception {
        String json = "{\"nombre\":\"Prueba\",\"correo\":\"CLIENTE@example.test\",\"clave\":\"" + CLAVE + "\",\"rol\":\"ADMIN\",\"activo\":false}";
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isForbidden());
        verifyNoInteractions(usuarios);
        mvc.perform(post("/api/auth/registro").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isAccepted());
        verify(usuarios).registrar("Prueba", CORREO, CLAVE);
    }

    @Test
    void inicioDeSesionPerfilYCierre() throws Exception {
        when(usuarios.loadUserByUsername(CORREO)).thenReturn(User.withUsername(CORREO)
                .password(claves.encode(CLAVE)).roles("CLIENTE").build());
        var resultado = mvc.perform(post("/api/auth/login").with(csrf()).param("correo", CORREO).param("clave", CLAVE))
                .andExpect(status().isNoContent()).andReturn();
        var sesion = (MockHttpSession) resultado.getRequest().getSession(false);
        assertNotNull(sesion);
        mvc.perform(get("/api/auth/me").session(sesion)).andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value(CORREO)).andExpect(jsonPath("$.roles[0]").value("ROLE_CLIENTE"))
                .andExpect(jsonPath("$.clave").doesNotExist());
        mvc.perform(post("/api/auth/logout").session(sesion).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void hashConSalYVerificacion() {
        String primero = claves.encode(CLAVE), segundo = claves.encode(CLAVE);
        assertNotEquals(primero, segundo);
        assertTrue(claves.matches(CLAVE, primero));
        assertFalse(claves.matches("otra clave ficticia", primero));
    }

    @Test
    void credencialesIncorrectasNoCreanSesionAutenticada() throws Exception {
        when(usuarios.loadUserByUsername(CORREO)).thenReturn(User.withUsername(CORREO)
                .password(claves.encode(CLAVE)).roles("CLIENTE").build());
        mvc.perform(post("/api/auth/login").with(csrf()).param("correo", CORREO).param("clave", "incorrecta"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void devuelveTokenCsrf() throws Exception {
        mvc.perform(get("/api/auth/csrf")).andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty()).andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN"));
    }

    @Test
    void limiteDeIntentosSeReinicia() {
        var limite = new LimiteAutenticacion();
        String ruta = "/api/auth/login";
        for (int i=0; i<10; i++) assertTrue(limite.permite("127.0.0.1", ruta, 1000));
        assertFalse(limite.permite("127.0.0.1", ruta, 1000));
        assertTrue(limite.permite("127.0.0.1", ruta, 61000));
    }

    @Test void limitaIntentosPorCuentaNormalizada() {
        var limite=new LimiteAutenticacion();
        for(int i=0;i<20;i++)assertTrue(limite.permiteCuenta(i%2==0?"CLIENTE@example.test":"cliente@example.test",1000));
        assertFalse(limite.permiteCuenta(" cliente@example.test ",1000));
        assertTrue(limite.permiteCuenta("otro@example.test",1000));
        assertTrue(limite.permiteCuenta("cliente@example.test",61000));
        assertFalse(limite.permiteCuenta("",61000));
    }
}
