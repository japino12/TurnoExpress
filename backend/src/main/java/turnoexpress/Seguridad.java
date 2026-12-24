package turnoexpress;

import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.security.web.csrf.CsrfFilter;

@Configuration
public class Seguridad {
    @Bean
    PasswordEncoder claves() {
        var pbkdf2 = new Pbkdf2PasswordEncoder("", 16, 600_000,
                Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256);
        return new DelegatingPasswordEncoder("pbkdf2-v1", Map.of("pbkdf2-v1", pbkdf2));
    }

    @Bean
    DaoAuthenticationProvider proveedor(Usuarios usuarios, PasswordEncoder claves) {
        var proveedor = new DaoAuthenticationProvider(usuarios);
        proveedor.setPasswordEncoder(claves);
        return proveedor;
    }

    @Bean
    SecurityFilterChain cadena(HttpSecurity http, DaoAuthenticationProvider proveedor) throws Exception {
        http.authenticationProvider(proveedor).authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET, "/", "/index.html", "/turnoexpress.css", "/turnoexpress.js").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/estado", "/api/estado/base-datos", "/api/disponibilidad", "/api/auth/csrf").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/registro", "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/auth/me").hasRole("CLIENTE")
                .requestMatchers(HttpMethod.GET, "/api/negocios", "/api/negocios/*/servicios").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/mis-negocios", "/api/mis-negocios/*/servicios").hasRole("CLIENTE")
                .requestMatchers(HttpMethod.POST, "/api/mis-negocios", "/api/mis-negocios/*/servicios").hasRole("CLIENTE")
                .requestMatchers(HttpMethod.PUT, "/api/mis-negocios/*/servicios/*").hasRole("CLIENTE")
                .requestMatchers(HttpMethod.GET, "/api/negocios/*/servicios/*/empleados").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/mis-negocios/*/empleados", "/api/mis-negocios/*/empleados/*/servicios", "/api/mis-negocios/*/empleados/*/horarios").hasRole("CLIENTE")
                .requestMatchers(HttpMethod.POST, "/api/mis-negocios/*/empleados/yo").hasRole("CLIENTE")
                .requestMatchers(HttpMethod.PUT, "/api/mis-negocios/*/empleados/*/servicios/*", "/api/mis-negocios/*/empleados/*/horarios/*").hasRole("CLIENTE")
                .requestMatchers(HttpMethod.GET, "/api/mis-citas").hasRole("CLIENTE")
                .requestMatchers(HttpMethod.POST, "/api/mis-citas", "/api/mis-citas/*/cancelar").hasRole("CLIENTE")
                .requestMatchers(HttpMethod.GET, "/api/mis-negocios/*/citas").hasRole("CLIENTE")
                .requestMatchers(HttpMethod.PATCH, "/api/mis-negocios/*/citas/*/estado").hasRole("CLIENTE")
                .requestMatchers("/admin", "/admin/**", "/api/admin", "/api/admin/**").denyAll()
                .anyRequest().denyAll())
            .headers(headers -> headers.contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self'; connect-src 'self'; object-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'self'")))
            .requestCache(cache -> cache.requestCache(new NullRequestCache()))
            .formLogin(login -> login.loginPage("/api/auth/login").loginProcessingUrl("/api/auth/login")
                .usernameParameter("correo").passwordParameter("clave")
                .successHandler((req, res, auth) -> res.setStatus(204))
                .failureHandler((req, res, error) -> res.setStatus(401)))
            .logout(logout -> logout.logoutUrl("/api/auth/logout")
                .logoutSuccessHandler((req, res, auth) -> res.setStatus(204)))
            .exceptionHandling(errors -> errors.authenticationEntryPoint((req, res, error) -> res.setStatus(401)))
            .addFilterBefore(new AuditoriaHttp(), CsrfFilter.class)
            .addFilterBefore(new LimiteAutenticacion(), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
