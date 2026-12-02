package com.kiki.turnos.panel;

import com.kiki.turnos.comun.ApiException;
import com.kiki.turnos.seguridad.Rol;
import com.kiki.turnos.seguridad.Sesion;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/** Disposición del panel (por usuario) y notas del equipo (por negocio). */
@Service
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class PanelService {
    public record Nota(Long id, String autor, String texto, OffsetDateTime creadoEn, boolean propia) {}

    private final PanelUsuarioRepository paneles;
    private final NotaEquipoRepository notas;
    private final Sesion sesion;
    private final Clock reloj;

    /** Vacía si nunca lo tocó: el front arma el panel por defecto de su rol. */
    @Transactional(readOnly = true)
    public List<Pieza> ver() {
        return paneles.findByUsuarioIdAndNegocioId(sesion.usuario().id(), sesion.negocioId())
                .map(PanelUsuario::getDisposicion).orElse(List.of());
    }

    @Transactional
    public void guardar(List<Pieza> piezas) {
        var u = sesion.usuario();
        var p = paneles.findByUsuarioIdAndNegocioId(u.id(), u.negocioId()).orElseGet(() -> {
            var nuevo = new PanelUsuario();
            nuevo.setNegocioId(u.negocioId());
            nuevo.setUsuarioId(u.id());
            return nuevo;
        });
        p.setDisposicion(new ArrayList<>(piezas));
        paneles.save(p);
    }

    @Transactional
    public void restablecer() {
        paneles.findByUsuarioIdAndNegocioId(sesion.usuario().id(), sesion.negocioId()).ifPresent(paneles::delete);
    }

    @Transactional(readOnly = true)
    public List<Nota> notas() {
        return notas.ultimas(sesion.negocioId(), PageRequest.of(0, 20)).stream().map(f -> {
            var n = (NotaEquipo) f[0];
            return new Nota(n.getId(), (String) f[1], n.getTexto(), n.getCreadoEn(),
                    n.getUsuarioId().equals(sesion.usuario().id()));
        }).toList();
    }

    @Transactional
    public void agregarNota(String texto) {
        var n = new NotaEquipo();
        n.setNegocioId(sesion.negocioId());
        n.setUsuarioId(sesion.usuario().id());
        n.setTexto(texto.strip());
        n.setCreadoEn(OffsetDateTime.now(reloj));
        notas.save(n);
    }

    /** Cada uno borra las suyas; el admin, cualquiera. */
    @Transactional
    public void borrarNota(Long id) {
        var u = sesion.usuario();
        notas.delete(notas.findByIdAndNegocioId(id, u.negocioId())
                .filter(n -> u.rol() == Rol.ADMIN || n.getUsuarioId().equals(u.id()))
                .orElseThrow(() -> ApiException.noEncontrado("La nota no existe")));
    }
}
