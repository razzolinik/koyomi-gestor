package com.kiki.turnos.turno;

import com.kiki.turnos.cliente.*;
import com.kiki.turnos.comun.ApiException;
import com.kiki.turnos.comun.Tokens;
import com.kiki.turnos.equipo.*;
import com.kiki.turnos.negocio.*;
import com.kiki.turnos.pago.*;
import com.kiki.turnos.seguridad.Sesion;
import com.kiki.turnos.turno.EventosTurno.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'RECEPCION')")
public class TurnoService {
    private final TurnoRepository turnos;
    private final ProfesionalRepository profesionales;
    private final ServicioRepository servicios;
    private final ProfesionalServicioRepository relaciones;
    private final ClienteRepository clientes;
    private final AtendidoRepository atendidos;
    private final ClienteService clienteService;
    private final NegocioRepository negocios;
    private final CamposExtraValidador campos;
    private final PagoRepository pagos;
    private final SeniaService senias;
    private final CicloTurnoService ciclo;
    private final ApplicationEventPublisher eventos;
    private final Sesion sesion;
    private final Clock reloj;

    /** Un PROFESIONAL solo ve su propia agenda. */
    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<TurnoResponse> agenda(OffsetDateTime desde, OffsetDateTime hasta) {
        if (!desde.isBefore(hasta) || Duration.between(desde, hasta).toDays() > 62) {
            throw ApiException.regla("El rango pedido no es válido");
        }
        return respuestas(turnos.agenda(sesion.negocioId(), desde, hasta).stream().filter(this::visible).toList());
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public TurnoResponse ver(Long id) { return respuesta(turno(id)); }

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<TurnoResponse> delCliente(Long clienteId) {
        return respuestas(turnos.delCliente(sesion.negocioId(), clienteId, PageRequest.of(0, 50)).stream()
                .filter(this::visible).toList());
    }

    @Transactional
    public TurnoResponse crear(TurnoRequest r) {
        Long negocioId = sesion.negocioId();
        Negocio n = negocios.findById(negocioId).orElseThrow();
        var t = new Turno();
        t.setNegocioId(negocioId);
        t.setProfesional(profesional(r.profesionalId()));
        t.setServicio(servicios.findByIdAndNegocioId(r.servicioId(), negocioId).filter(Servicio::isActivo)
                .orElseThrow(() -> ApiException.noEncontrado("El servicio no existe")));
        exigirQueHaga(t.getProfesional(), t.getServicio());
        t.setCliente(clienteDe(r, negocioId));
        t.setAtendido(atendidoDe(r, n, t.getCliente()));
        t.setInicio(r.inicio());
        t.setFin(r.inicio().plusMinutes(t.getServicio().getDuracionMin()));
        t.setOrigen(Turno.Origen.RECEPCION);
        t.setNotas(r.notas());
        t.setCampos(campos.validar(n, CampoDef.Destino.TURNO, r.campos()));
        t.setTokenPublico(Tokens.nuevo());
        // La seña pedida por recepción no vence sola: se cobra en el mostrador.
        ciclo.crear(t, r.pedirSenia(), null);
        return respuesta(t);
    }

    @Transactional
    public TurnoResponse reprogramar(Long id, OffsetDateTime inicio, Long profesionalId) {
        var t = turno(id);
        var anterior = t.getInicio();
        var p = profesional(profesionalId);
        if (!p.getId().equals(t.getProfesional().getId())) exigirQueHaga(p, t.getServicio());
        t.reprogramar(inicio, Duration.between(t.getInicio(), t.getFin()), p);
        turnos.saveAndFlush(t);
        eventos.publishEvent(new TurnoReprogramado(t, anterior));
        return respuesta(t);
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public TurnoResponse marcarLlegada(Long id) {
        var t = turno(id);
        t.llego(OffsetDateTime.now(reloj));
        return actualizado(t, "LLEGADA");
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public TurnoResponse atender(Long id) {
        var t = turno(id);
        t.atender();
        return actualizado(t, "ATENDIDO");
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public TurnoResponse marcarAusente(Long id) {
        var t = turno(id);
        t.marcarAusente();
        senias.marcarPerdida(t);
        return actualizado(t, "AUSENTE");
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public TurnoResponse editarNotas(Long id, String notas) {
        var t = turno(id);
        t.setNotas(notas);
        return actualizado(t, "NOTAS");
    }

    /** Confirma sin cobrar: recepción decide no exigir la seña. */
    @Transactional
    public TurnoResponse confirmar(Long id) {
        var t = turno(id);
        senias.anularPendiente(t);
        ciclo.confirmar(t, false);
        return respuesta(t);
    }

    @Transactional
    public TurnoResponse cancelar(Long id, MotivoCancelacion motivo) {
        if (motivo == MotivoCancelacion.SENIA_VENCIDA) throw ApiException.regla("Motivo inválido");
        var t = turno(id);
        ciclo.cancelar(t, motivo);
        return respuesta(t);
    }

    /** Seña en efectivo o transferencia. Si el turno estaba pendiente, queda confirmado. */
    @Transactional
    public TurnoResponse cobrarSenia(Long id, MedioPago medio) {
        if (medio == MedioPago.MERCADO_PAGO) throw ApiException.regla("Mercado Pago se confirma solo, por su aviso");
        var t = turno(id);
        t.exigirVigente("cobrar la seña de");
        senias.cobrarManual(t, medio);
        if (t.getEstado() == EstadoTurno.PENDIENTE) {
            ciclo.confirmar(t, true);
        } else {
            actualizado(t, "SENIA");
        }
        return respuesta(t);
    }

    // --- privados

    private TurnoResponse actualizado(Turno t, String accion) {
        turnos.saveAndFlush(t);
        eventos.publishEvent(new TurnoActualizado(t, accion));
        return respuesta(t);
    }

    private Cliente clienteDe(TurnoRequest r, Long negocioId) {
        if (r.clienteId() != null) {
            return clientes.findByIdAndNegocioId(r.clienteId(), negocioId)
                    .orElseThrow(() -> ApiException.noEncontrado("El cliente no existe"));
        }
        if (r.clienteNuevo() == null) throw ApiException.regla("Elegí un cliente");
        return clienteService.alta(r.clienteNuevo());
    }

    private Atendido atendidoDe(TurnoRequest r, Negocio n, Cliente c) {
        if (!n.isUsaAtendido()) return null;
        if (r.atendidoId() != null) {
            return atendidos.findByIdAndNegocioId(r.atendidoId(), n.getId())
                    .filter(a -> a.getCliente().getId().equals(c.getId()))
                    .orElseThrow(() -> ApiException.noEncontrado("No existe o no es de ese cliente"));
        }
        if (r.atendidoNuevo() == null) {
            throw ApiException.regla("Falta elegir: " + n.getVocabulario().getOrDefault("atendido", "a quién se atiende"));
        }
        return clienteService.altaAtendido(c, r.atendidoNuevo());
    }

    private Profesional profesional(Long id) {
        return profesionales.findByIdAndNegocioId(id, sesion.negocioId()).filter(Profesional::isActivo)
                .orElseThrow(() -> ApiException.noEncontrado("El profesional no existe"));
    }

    private void exigirQueHaga(Profesional p, Servicio s) {
        if (!relaciones.existsByNegocioIdAndProfesionalIdAndServicioId(p.getNegocioId(), p.getId(), s.getId())) {
            throw ApiException.regla("%s no hace %s".formatted(p.getNombre(), s.getNombre()));
        }
    }

    /** Siempre por id Y negocio: cambiar el id en la URL no alcanza para ver turnos ajenos. */
    private Turno turno(Long id) {
        return turnos.buscar(id, sesion.negocioId()).filter(this::visible)
                .orElseThrow(() -> ApiException.noEncontrado("El turno no existe"));
    }

    private boolean visible(Turno t) {
        return !sesion.esProfesional() || sesion.usuario().id().equals(t.getProfesional().getUsuarioId());
    }

    private TurnoResponse respuesta(Turno t) { return respuestas(List.of(t)).getFirst(); }

    /** La seña que se muestra es la vigente; si no hay, la del último intento. */
    private List<TurnoResponse> respuestas(List<Turno> lista) {
        if (lista.isEmpty()) return List.of();
        Map<Long, Pago> ultimo = pagos.deTurnos(sesion.negocioId(), lista.stream().map(Turno::getId).toList()).stream()
                .collect(Collectors.toMap(p -> p.getTurno().getId(), p -> p,
                        (a, b) -> a.vigente() ? a : b));
        return lista.stream().map(t -> TurnoResponse.de(t, ultimo.get(t.getId()))).toList();
    }
}
