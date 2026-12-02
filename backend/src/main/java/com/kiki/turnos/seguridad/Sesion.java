package com.kiki.turnos.seguridad;

import com.kiki.turnos.comun.ApiException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Punto único de donde los services sacan el negocio del usuario logueado. */
@Component
public class Sesion {
    public UsuarioActual usuario() {
        return opcional().orElseThrow(() -> ApiException.noAutenticado("Iniciá sesión"));
    }

    public Optional<UsuarioActual> opcional() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof UsuarioActual u ? Optional.of(u) : Optional.empty();
    }

    public Long negocioId() { return usuario().negocioId(); }

    public boolean esProfesional() { return usuario().rol() == Rol.PROFESIONAL; }
}
