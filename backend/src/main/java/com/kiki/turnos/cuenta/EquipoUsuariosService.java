package com.kiki.turnos.cuenta;

import com.kiki.turnos.auditoria.AuditoriaService;
import com.kiki.turnos.comun.ApiException;
import com.kiki.turnos.comun.Tokens;
import com.kiki.turnos.cuenta.CuentaDtos.*;
import com.kiki.turnos.equipo.ProfesionalRepository;
import com.kiki.turnos.seguridad.Rol;
import com.kiki.turnos.seguridad.Sesion;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/** Solo un ADMIN del negocio invita usuarios y asigna roles. */
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class EquipoUsuariosService {
    private static final Duration VIGENCIA = Duration.ofDays(7);

    private final UsuarioRepository usuarios;
    private final ProfesionalRepository profesionales;
    private final AuditoriaService auditoria;
    private final Sesion sesion;
    private final Clock reloj;

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarios.findByNegocioIdOrderByNombre(sesion.negocioId()).stream().map(UsuarioResponse::de).toList();
    }

    @Transactional
    public InvitacionCreada invitar(InvitarRequest r) {
        var ahora = OffsetDateTime.now(reloj);
        var u = new Usuario();
        u.setNegocioId(sesion.negocioId());
        u.setNombre(r.nombre().strip());
        u.setEmail(r.email().strip().toLowerCase());
        u.setRol(r.rol());
        u.setCreadoEn(ahora);
        // Se guarda solo el hash: el token se muestra una única vez, para armar el link.
        var token = Tokens.nuevo();
        u.setInvitacionHash(Tokens.sha256(token));
        u.setInvitacionVence(ahora.plus(VIGENCIA));
        usuarios.saveAndFlush(u);
        if (r.profesionalId() != null) {
            var p = profesionales.findByIdAndNegocioId(r.profesionalId(), sesion.negocioId())
                    .orElseThrow(() -> ApiException.noEncontrado("El profesional no existe"));
            if (p.getUsuarioId() != null) throw ApiException.regla("Ese profesional ya tiene un usuario");
            p.setUsuarioId(u.getId());
        }
        auditoria.registrar(u.getNegocioId(), "usuario", u.getId(), "INVITAR", Map.of("rol", r.rol().name()));
        return new InvitacionCreada(UsuarioResponse.de(u), token);
    }

    @Transactional
    public UsuarioResponse cambiar(Long id, CambiarUsuarioRequest r) {
        var u = usuarios.findByIdAndNegocioId(id, sesion.negocioId())
                .orElseThrow(() -> ApiException.noEncontrado("El usuario no existe"));
        boolean dejaDeSerAdmin = u.getRol() == Rol.ADMIN && u.isActivo() && (r.rol() != Rol.ADMIN || !r.activo());
        if (dejaDeSerAdmin
                && usuarios.countByNegocioIdAndRolAndActivoTrueAndPasswordHashNotNull(u.getNegocioId(), Rol.ADMIN) <= 1) {
            throw ApiException.regla("El negocio necesita al menos un administrador activo");
        }
        u.setRol(r.rol());
        u.setActivo(r.activo());
        u.setVersionSesion(u.getVersionSesion() + 1);
        auditoria.registrar(u.getNegocioId(), "usuario", u.getId(), "CAMBIAR",
                Map.of("rol", r.rol().name(), "activo", r.activo()));
        return UsuarioResponse.de(u);
    }
}
