package com.kiki.turnos.publico;

import com.kiki.turnos.cliente.*;
import com.kiki.turnos.comun.ApiException;
import com.kiki.turnos.comun.Tokens;
import com.kiki.turnos.equipo.*;
import com.kiki.turnos.negocio.*;
import com.kiki.turnos.pago.EstadoSenia;
import com.kiki.turnos.pago.PagoRepository;
import com.kiki.turnos.publico.PublicoDtos.*;
import com.kiki.turnos.turno.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;

/** Lo que puede hacer un cliente sin cuenta. Nunca devuelve datos de otros clientes. */
@Service
@RequiredArgsConstructor
public class ReservaPublicaService {
    private static final int MAX_DIAS_CONSULTA = 31;
    private static final int MAX_RESERVAS_FUTURAS = 4;
    private static final Set<EstadoTurno> VIGENTES = EnumSet.of(EstadoTurno.PENDIENTE, EstadoTurno.CONFIRMADO);

    private final NegocioRepository negocios;
    private final ServicioRepository servicios;
    private final ProfesionalRepository profesionales;
    private final ProfesionalServicioRepository relaciones;
    private final ClienteRepository clientes;
    private final AtendidoRepository atendidos;
    private final TurnoRepository turnos;
    private final PagoRepository pagos;
    private final AgendaService agenda;
    private final CamposExtraValidador campos;
    private final CicloTurnoService ciclo;
    private final Clock reloj;

    @Transactional(readOnly = true)
    public NegocioPublico ver(String slug) {
        var n = negocio(slug);
        var activos = profesionales.findByNegocioIdOrderById(n.getId()).stream().filter(Profesional::isActivo).toList();
        var idsActivos = activos.stream().map(Profesional::getId).toList();
        var rel = relaciones.findByNegocioId(n.getId());
        var lista = servicios.findByNegocioIdOrderById(n.getId()).stream()
                .filter(s -> s.isActivo() && s.isReservableOnline())
                .map(s -> new ServicioPublico(s.getId(), s.getNombre(), s.getDuracionMin(), s.getPrecio(),
                        s.isPideSenia() ? s.montoSenia() : null,
                        rel.stream().filter(r -> r.getServicioId().equals(s.getId())
                                && idsActivos.contains(r.getProfesionalId()))
                                .map(ProfesionalServicio::getProfesionalId).toList()))
                .filter(s -> !s.profesionales().isEmpty())
                .toList();
        return new NegocioPublico(n.getNombre(), n.getTelefono(), n.getZonaHoraria(), n.getAcento(), n.isUsaAtendido(),
                n.getVocabulario(), n.getCampos().stream().filter(CampoDef::publico).toList(),
                n.getAnticipacionMaxDias(), n.getSeniaVenceMin(), n.getSeniaHorasDevolucion(), lista,
                activos.stream().map(p -> new ProfesionalPublico(p.getId(), p.getNombre())).toList());
    }

    @Transactional(readOnly = true)
    public List<AgendaService.Hueco> disponibilidad(String slug, Long servicioId, Long profesionalId,
                                                    LocalDate desde, LocalDate hasta) {
        var n = negocio(slug);
        if (hasta.isBefore(desde) || desde.plusDays(MAX_DIAS_CONSULTA).isBefore(hasta)) {
            throw ApiException.regla("El rango pedido no es válido");
        }
        return huecos(n, servicio(n, servicioId), profesionalId, desde, hasta);
    }

    @Transactional
    public ReservaCreada reservar(String slug, ReservaRequest r) {
        var n = negocio(slug);
        var s = servicio(n, r.servicioId());
        // Se recalcula acá: el horario que manda el navegador tiene que ser uno de los que se ofrecen.
        var dia = r.inicio().atZoneSameInstant(n.zona()).toLocalDate();
        var hueco = huecos(n, s, r.profesionalId(), dia, dia).stream()
                .filter(h -> h.inicio().isEqual(r.inicio())).findFirst()
                .orElseThrow(() -> ApiException.conflicto("HORARIO_OCUPADO", "Ese horario se acaba de ocupar"));

        var cliente = clientes.findByNegocioIdAndTelefono(n.getId(), r.telefono()).orElseGet(() -> clienteNuevo(n, r));
        if (r.aceptaWhatsapp()) cliente.setAceptaWhatsapp(true);
        var ahora = OffsetDateTime.now(reloj);
        if (turnos.contarFuturos(n.getId(), cliente.getId(), ahora, VIGENTES) >= MAX_RESERVAS_FUTURAS) {
            throw ApiException.regla("Ya tenés varias reservas pendientes. Para sacar otra, comunicate con el local");
        }

        var t = new Turno();
        t.setNegocioId(n.getId());
        t.setProfesional(profesionales.findByIdAndNegocioId(hueco.profesionalId(), n.getId()).orElseThrow());
        t.setServicio(s);
        t.setCliente(cliente);
        t.setAtendido(atendido(n, cliente, r));
        t.setInicio(hueco.inicio());
        t.setFin(hueco.fin());
        t.setOrigen(Turno.Origen.PUBLICO);
        t.setCampos(campos.validar(n, CampoDef.Destino.TURNO, r.camposTurno(), true));
        t.setTokenPublico(Tokens.nuevo());
        ciclo.crear(t, true, ahora.plusMinutes(n.getSeniaVenceMin()));
        return new ReservaCreada(t.getTokenPublico());
    }

    @Transactional(readOnly = true)
    public ReservaResponse verReserva(String token) { return respuesta(turno(token)); }

    @Transactional
    public ReservaResponse cancelar(String token) {
        var t = turno(token);
        if (!t.getInicio().isAfter(OffsetDateTime.now(reloj))) throw ApiException.regla("Ese turno ya empezó");
        ciclo.cancelar(t, MotivoCancelacion.CLIENTE);
        return respuesta(t);
    }

    // --- privados

    private List<AgendaService.Hueco> huecos(Negocio n, Servicio s, Long profesionalId, LocalDate desde, LocalDate hasta) {
        var ahora = reloj.instant();
        var hoy = LocalDate.ofInstant(ahora, n.zona());
        var primero = desde.isBefore(hoy) ? hoy : desde;
        var ultimo = hasta.isAfter(hoy.plusDays(n.getAnticipacionMaxDias())) ? hoy.plusDays(n.getAnticipacionMaxDias()) : hasta;
        var hacen = relaciones.findByNegocioId(n.getId()).stream()
                .filter(x -> x.getServicioId().equals(s.getId())).map(ProfesionalServicio::getProfesionalId).toList();
        var candidatos = profesionales.findByNegocioIdOrderById(n.getId()).stream()
                .filter(p -> p.isActivo() && hacen.contains(p.getId()))
                .filter(p -> profesionalId == null || p.getId().equals(profesionalId)).toList();
        return agenda.huecos(n, candidatos, Duration.ofMinutes(s.getDuracionMin()), Duration.ofMinutes(s.getMargenMin()),
                primero, ultimo, ahora.plus(Duration.ofHours(n.getAnticipacionMinHoras())));
    }

    private Cliente clienteNuevo(Negocio n, ReservaRequest r) {
        var c = new Cliente();
        c.setNegocioId(n.getId());
        c.setNombre(r.nombre().strip());
        c.setTelefono(r.telefono());
        c.setEmail(r.email() == null || r.email().isBlank() ? null : r.email().strip());
        c.setCampos(campos.validar(n, CampoDef.Destino.CLIENTE, r.camposCliente(), true));
        c.setCreadoEn(OffsetDateTime.now(reloj));
        return clientes.saveAndFlush(c);
    }

    /** Si ya hay una mascota con ese nombre se usa esa, sin pisar sus datos. */
    private Atendido atendido(Negocio n, Cliente c, ReservaRequest r) {
        if (!n.isUsaAtendido()) return null;
        if (r.atendido() == null || r.atendido().isBlank()) {
            throw ApiException.regla("Falta completar: " + n.getVocabulario().getOrDefault("atendido", "nombre"));
        }
        String nombre = r.atendido().strip();
        return atendidos.findFirstByNegocioIdAndClienteIdAndNombreIgnoreCaseAndActivoTrue(n.getId(), c.getId(), nombre)
                .orElseGet(() -> {
                    var a = new Atendido();
                    a.setNegocioId(n.getId());
                    a.setCliente(c);
                    a.setNombre(nombre);
                    a.setCampos(campos.validar(n, CampoDef.Destino.ATENDIDO, r.camposAtendido(), true));
                    return atendidos.save(a);
                });
    }

    private Negocio negocio(String slug) {
        return negocios.findBySlug(slug).filter(Negocio::isReservaOnline)
                .orElseThrow(() -> ApiException.noEncontrado("Este negocio no tiene reservas online"));
    }

    private Servicio servicio(Negocio n, Long id) {
        return servicios.findByIdAndNegocioId(id, n.getId()).filter(s -> s.isActivo() && s.isReservableOnline())
                .orElseThrow(() -> ApiException.noEncontrado("Ese servicio no se reserva online"));
    }

    private Turno turno(String token) {
        return turnos.buscarPorToken(token).orElseThrow(() -> ApiException.noEncontrado("La reserva no existe"));
    }

    private ReservaResponse respuesta(Turno t) {
        var n = negocios.findById(t.getNegocioId()).orElseThrow();
        var lista = pagos.deTurnos(n.getId(), List.of(t.getId()));
        var p = lista.stream().reduce((a, b) -> a.vigente() ? a : b).orElse(null);
        return new ReservaResponse(n.getNombre(), n.getSlug(), n.getTelefono(), n.getZonaHoraria(), n.getAcento(),
                t.getServicio().getNombre(), t.getProfesional().getNombre(), t.getInicio(), t.getFin(), t.getEstado(),
                p == null ? EstadoSenia.NO_REQUIERE : p.getEstado(), p == null ? null : p.getMonto(),
                p == null ? null : p.getVenceEn(), n.getSeniaHorasDevolucion(),
                t.getEstado().ocupaHorario() && t.getInicio().isAfter(OffsetDateTime.now(reloj)));
    }
}
