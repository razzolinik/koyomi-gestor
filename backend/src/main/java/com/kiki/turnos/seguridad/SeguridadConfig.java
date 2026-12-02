package com.kiki.turnos.seguridad;

import com.kiki.turnos.comun.AppPropiedades;
import com.kiki.turnos.cuenta.UsuarioRepository;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.*;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.util.StringUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.util.List;
import java.util.function.Supplier;

@Configuration
@EnableMethodSecurity
public class SeguridadConfig {

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, JwtServicio jwt, UsuarioRepository usuarios, AppPropiedades app)
            throws Exception {
        var csrf = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrf.setCookieCustomizer(c -> c.secure(app.cookieSegura()).sameSite("Lax").path("/"));

        return http
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .cors(c -> {})
                .csrf(c -> c
                        .csrfTokenRepository(csrf)
                        .csrfTokenRequestHandler(new CsrfParaSpa())
                        // Mercado Pago no puede mandar el token: ese aviso se valida por firma HMAC.
                        .ignoringRequestMatchers("/api/publico/pagos/webhook"))
                .addFilterBefore(new JwtCookieFilter(jwt, usuarios), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(a -> a
                        .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                        .requestMatchers("/api/auth/me").authenticated()
                        .requestMatchers("/api/auth/**", "/api/publico/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/presets").permitAll()
                        .requestMatchers("/actuator/health/**", "/swagger", "/swagger-ui/**", "/v3/api-docs/**")
                        .permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((q, r, x) -> problema(r, 401, "NO_AUTENTICADO", "Iniciá sesión"))
                        .accessDeniedHandler((q, r, x) -> problema(r, 403,
                                x instanceof CsrfException ? "CSRF" : "SIN_PERMISO",
                                "No tenés permiso para hacer esto")))
                .headers(h -> h
                        .referrerPolicy(p -> p.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.SAME_ORIGIN))
                        .contentSecurityPolicy(p -> p.policyDirectives(
                                "default-src 'self'; frame-ancestors 'none'; object-src 'none'; "
                                        + "style-src 'self' 'unsafe-inline'; img-src 'self' data:")))
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    /** CORS abierto solo para el dominio del front. */
    @Bean
    CorsConfigurationSource corsConfigurationSource(AppPropiedades app) {
        var c = new CorsConfiguration();
        c.setAllowedOrigins(List.of(app.frontUrl()));
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
        c.setAllowedHeaders(List.of("Content-Type", "X-XSRF-TOKEN"));
        c.setAllowCredentials(true);
        var fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/api/**", c);
        return fuente;
    }

    private static void problema(HttpServletResponse r, int estado, String codigo, String detalle) throws IOException {
        r.setStatus(estado);
        r.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        r.setCharacterEncoding("UTF-8");
        r.getWriter().write("{\"status\":%d,\"codigo\":\"%s\",\"detail\":\"%s\"}".formatted(estado, codigo, detalle));
    }

    /** Receta de Spring Security para SPAs: el token crudo viene por header; si no, protección BREACH. */
    private static final class CsrfParaSpa implements CsrfTokenRequestHandler {
        private final CsrfTokenRequestHandler plano = new CsrfTokenRequestAttributeHandler();
        private final CsrfTokenRequestHandler xor = new XorCsrfTokenRequestAttributeHandler();

        @Override
        public void handle(HttpServletRequest req, HttpServletResponse res, Supplier<CsrfToken> token) {
            xor.handle(req, res, token);
            token.get(); // fuerza que la cookie XSRF-TOKEN salga en la respuesta
        }

        @Override
        public String resolveCsrfTokenValue(HttpServletRequest req, CsrfToken token) {
            return (StringUtils.hasText(req.getHeader(token.getHeaderName())) ? plano : xor)
                    .resolveCsrfTokenValue(req, token);
        }
    }
}
