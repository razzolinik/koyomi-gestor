package com.kiki.turnos.cuenta;

import com.kiki.turnos.comun.ApiException;
import com.kiki.turnos.comun.Tokens;
import com.kiki.turnos.cuenta.CuentaDtos.*;
import com.kiki.turnos.equipo.Profesional;
import com.kiki.turnos.equipo.ProfesionalRepository;
import com.kiki.turnos.negocio.*;
import com.kiki.turnos.seguridad.Rol;
import com.kiki.turnos.seguridad.Sesion;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/** Registro, login y aceptación de invitaciones: lo único que se puede hacer sin estar logueado. */
@Service
@RequiredArgsConstructor
public class CuentaService {
    private static final int MAX_FALLOS = 5;
    private static final Duration BLOQUEO = Duration.ofMinutes(15);
    private static final String CREDENCIALES = "Email o contraseña incorrectos";

    private final UsuarioRepository usuarios;
    private final NegocioRepository negocios;
    private final ProfesionalRepository profesionales;
    private final PresetRubroFactory presets;
    private final PasswordEncoder encoder;
    private final Sesion sesion;
    private final Clock reloj;
    private String hashSenuelo;

    @Transactional
    public Usuario registrar(RegistroRequest r) {
        if (!ZoneId.getAvailableZoneIds().contains(r.zonaHoraria())) throw ApiException.regla("Zona horaria desconocida");
        var ahora = OffsetDateTime.now(reloj);
        var n = new Negocio();
        n.setNombre(r.negocio().strip());
        n.setTelefono(r.telefono());
        n.setZonaHoraria(r.zonaHoraria());
        n.setSlug(r.slug());
        n.setCreadoEn(ahora);
        presets.configurar(n, r.rubro());
        negocios.saveAndFlush(n);
        presets.precargarServicios(n);

        var u = new Usuario();
        u.setNegocioId(n.getId());
        u.setNombre(r.nombre().strip());
        u.setEmail(r.email().strip().toLowerCase());
        u.setPasswordHash(hash(r.password()));
        u.setRol(Rol.ADMIN);
        u.setCreadoEn(ahora);
        return usuarios.saveAndFlush(u);
    }

    /** No hace rollback al fallar: los intentos tienen que quedar contados. */
    @Transactional(noRollbackFor = ApiException.class)
    public Usuario ingresar(LoginRequest r) {
        var ahora = OffsetDateTime.now(reloj);
        var u = usuarios.buscarPorEmail(r.email().strip()).orElse(null);
        // Siempre se compara un hash, exista o no el email: así el tiempo de respuesta no lo delata.
        boolean coincide = encoder.matches(r.password(),
                u == null || u.getPasswordHash() == null ? senuelo() : u.getPasswordHash());
        if (u == null || u.getPasswordHash() == null || !u.isActivo()) throw ApiException.noAutenticado(CREDENCIALES);
        if (u.getBloqueadoHasta() != null && u.getBloqueadoHasta().isAfter(ahora)) {
            throw ApiException.demasiadosIntentos("Cuenta bloqueada por varios intentos fallidos. Probá en unos minutos");
        }
        if (!coincide) {
            u.setIntentosFallidos(u.getIntentosFallidos() + 1);
            if (u.getIntentosFallidos() >= MAX_FALLOS) {
                u.setIntentosFallidos(0);
                u.setBloqueadoHasta(ahora.plus(BLOQUEO));
            }
            throw ApiException.noAutenticado(CREDENCIALES);
        }
        u.setIntentosFallidos(0);
        u.setBloqueadoHasta(null);
        return u;
    }

    @Transactional(readOnly = true)
    public InvitacionInfo verInvitacion(String token) {
        var u = invitado(token);
        var negocio = negocios.findById(u.getNegocioId()).orElseThrow();
        return new InvitacionInfo(negocio.getNombre(), u.getNombre(), u.getEmail());
    }

    @Transactional
    public Usuario aceptar(AceptarRequest r) {
        var u = invitado(r.token());
        u.setPasswordHash(hash(r.password()));
        u.setInvitacionHash(null);
        u.setInvitacionVence(null);
        return u;
    }

    @Transactional(readOnly = true)
    public SesionResponse yo() {
        var u = sesion.usuario();
        var profesional = profesionales.findByUsuarioIdAndNegocioId(u.id(), u.negocioId());
        return new SesionResponse(u.id(), u.nombre(), u.email(), u.rol(),
                profesional.map(Profesional::getId).orElse(null));
    }

    /** Cierra la sesión en todos lados: invalida los JWT ya emitidos. */
    @Transactional
    public void salir() {
        sesion.opcional().flatMap(a -> usuarios.findByIdAndNegocioId(a.id(), a.negocioId()))
                .ifPresent(u -> u.setVersionSesion(u.getVersionSesion() + 1));
    }

    private Usuario invitado(String token) {
        return usuarios.findByInvitacionHash(Tokens.sha256(token))
                .filter(u -> u.isActivo() && u.getInvitacionVence().isAfter(OffsetDateTime.now(reloj)))
                .orElseThrow(() -> ApiException.noEncontrado("La invitación no existe o ya venció"));
    }

    private String hash(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) throw ApiException.regla("La contraseña es muy larga");
        return encoder.encode(password);
    }

    private synchronized String senuelo() {
        if (hashSenuelo == null) hashSenuelo = encoder.encode(Tokens.nuevo());
        return hashSenuelo;
    }
}
