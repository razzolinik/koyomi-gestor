package com.kiki.turnos.seguridad;

import com.kiki.turnos.cuenta.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

import java.io.IOException;
import java.util.List;

/**
 * Lee el JWT de la cookie. No se usa oauth2ResourceServer a propósito: exime de CSRF a los
 * requests con bearer token, y acá el token viaja en una cookie, así que CSRF sí hace falta.
 */
@RequiredArgsConstructor
public class JwtCookieFilter extends OncePerRequestFilter {
    private final JwtServicio jwt;
    private final UsuarioRepository usuarios;

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain cadena)
            throws ServletException, IOException {
        var cookie = WebUtils.getCookie(req, JwtServicio.COOKIE);
        if (cookie != null && !cookie.getValue().isBlank()) {
            jwt.leer(cookie.getValue()).ifPresent(token -> {
                Number version = token.getClaim("v");
                usuarios.findById(Long.valueOf(token.getSubject()))
                        .filter(u -> u.isActivo() && version != null && u.getVersionSesion() == version.intValue())
                        .ifPresent(u -> {
                            var actual = new UsuarioActual(
                                    u.getId(), u.getNegocioId(), u.getRol(), u.getNombre(), u.getEmail());
                            var contexto = SecurityContextHolder.createEmptyContext();
                            contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(actual, null,
                                    List.of(new SimpleGrantedAuthority("ROLE_" + u.getRol()))));
                            SecurityContextHolder.setContext(contexto);
                        });
            });
        }
        cadena.doFilter(req, res);
    }
}
