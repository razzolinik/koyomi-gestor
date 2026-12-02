package com.kiki.turnos.panel;

import com.kiki.turnos.equipo.*;
import com.kiki.turnos.negocio.Negocio;
import com.kiki.turnos.negocio.NegocioRepository;
import com.kiki.turnos.notificacion.Notificacion;
import com.kiki.turnos.notificacion.NotificacionRepository;
import com.kiki.turnos.pago.PagoRepository;
import com.kiki.turnos.seguridad.Sesion;
import com.kiki.turnos.turno.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

/** Datos de los widgets y los reportes. Cada widget tiene su endpoint. */
@Service
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'RECEPCION')")
public class WidgetService {
    public record HuecoLibre(Long profesionalId, String profesional, OffsetDateTime inicio, OffsetDateTime fin) {}
    public record SeniaPendiente(Long turnoId, String quien, String telefono, String servicio, OffsetDateTime inicio,
                                 BigDecimal monto, OffsetDateTime venceEn) {}
    public record Recordatorios(long enviados, long pendientes, long conError, List<RecordatorioError> errores) {}
    public record RecordatorioError(String destino, String error, int intentos) {}
    public record OcupacionDia(LocalDate dia, Long profesionalId, String profesional, long ocupados, long disponibles) {}
    public record Ausentismo(long total, long atendidos, long ausentes, long cancelados) {}
    public record PorServicio(String servicio, long cantidad) {}
    public record Seguimiento(String tipo, List<SeguimientoItem> items) {}
    public record SeguimientoItem(Long clienteId, String quien, String telefono, LocalDate fecha) {}

    private static final Set<Notificacion.Tipo> RECORDATORIOS =
            EnumSet.of(Notificacion.Tipo.RECORDATORIO_24H, Notificacion.Tipo.RECORDATORIO_2H);

    private final ConsultasRepository consultas;
    private final TurnoService turnos;
    private final AgendaService agenda;
    private final ProfesionalRepository profesionales;
    private final ServicioRepository servicios;
    private final ProfesionalServicioRepository relaciones;
    private final PagoRepository pagos;
    private final NotificacionRepository notificaciones;
    private final NegocioRepository negocios;
    private final Sesion sesion;
    private final Clock reloj;

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<TurnoResponse> turnosDeHoy() {
        var n = negocio();
        var hoy = hoy(n);
        return turnos.agenda(hoy.atStartOfDay(n.zona()).toOffsetDateTime(),
                        hoy.plusDays(1).atStartOfDay(n.zona()).toOffsetDateTime()).stream()
                .filter(t -> t.estado() != EstadoTurno.CANCELADO).toList();
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<TurnoResponse> salaDeEspera() {
        return turnosDeHoy().stream().filter(t -> t.llegadaEn() != null && t.estado().ocupaHorario())
                .sorted(Comparator.comparing(TurnoResponse::llegadaEn)).toList();
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public Optional<TurnoResponse> proximoTurno() {
        var ahora = OffsetDateTime.now(reloj);
        return turnos.agenda(ahora, ahora.plusDays(14)).stream()
                .filter(t -> t.estado().ocupaHorario() && !t.inicio().isBefore(ahora)).findFirst();
    }

    /** Sin servicio elegido busca huecos de 30 minutos con cualquier profesional. */
    @Transactional(readOnly = true)
    public List<HuecoLibre> huecosLibres(Long servicioId) {
        var n = negocio();
        var activos = profesionales.findByNegocioIdOrderById(n.getId()).stream().filter(Profesional::isActivo).toList();
        var duracion = Duration.ofMinutes(30);
        var margen = Duration.ZERO;
        if (servicioId != null) {
            var s = servicios.findByIdAndNegocioId(servicioId, n.getId()).orElseThrow(
                    () -> com.kiki.turnos.comun.ApiException.noEncontrado("El servicio no existe"));
            var hacen = relaciones.findByNegocioId(n.getId()).stream().filter(r -> r.getServicioId().equals(servicioId))
                    .map(ProfesionalServicio::getProfesionalId).toList();
            activos = activos.stream().filter(p -> hacen.contains(p.getId())).toList();
            duracion = Duration.ofMinutes(s.getDuracionMin());
            margen = Duration.ofMinutes(s.getMargenMin());
        }
        var nombres = activos.stream().collect(Collectors.toMap(Profesional::getId, Profesional::getNombre));
        return agenda.huecos(n, activos, duracion, margen, hoy(n), hoy(n).plusDays(7), reloj.instant()).stream()
                .limit(12).map(h -> new HuecoLibre(h.profesionalId(), nombres.get(h.profesionalId()), h.inicio(), h.fin()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SeniaPendiente> seniasPendientes() {
        return pagos.pendientes(sesion.negocioId()).stream().map(p -> {
            var t = p.getTurno();
            return new SeniaPendiente(t.getId(), t.aQuien(), t.getCliente().getTelefono(), t.getServicio().getNombre(),
                    t.getInicio(), p.getMonto(), p.getVenceEn());
        }).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public Recordatorios recordatorios() {
        var ahora = OffsetDateTime.now(reloj);
        Map<Notificacion.Estado, Long> c = new EnumMap<>(Notificacion.Estado.class);
        notificaciones.contarPorEstado(sesion.negocioId(), RECORDATORIOS, ahora.minusDays(7), ahora.plusDays(7))
                .forEach(f -> c.put((Notificacion.Estado) f[0], (Long) f[1]));
        return new Recordatorios(c.getOrDefault(Notificacion.Estado.ENVIADO, 0L),
                c.getOrDefault(Notificacion.Estado.PENDIENTE, 0L), c.getOrDefault(Notificacion.Estado.ERROR, 0L),
                notificaciones.conError(sesion.negocioId(), ahora.minusDays(7), PageRequest.of(0, 5)).stream()
                        .map(x -> new RecordatorioError(x.getDestino(), x.getError(), x.getIntentos())).toList());
    }

    /** Minutos ocupados y disponibles por día y profesional, para la semana de la fecha pedida. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<OcupacionDia> ocupacion(LocalDate fecha) {
        var n = negocio();
        var lunes = (fecha == null ? hoy(n) : fecha).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        var activos = profesionales.findByNegocioIdOrderById(n.getId()).stream().filter(Profesional::isActivo).toList();
        var ids = activos.stream().map(Profesional::getId).toList();
        var disponibles = agenda.minutosDeAtencion(n, ids, lunes, lunes.plusDays(6));
        Map<String, Long> ocupados = consultas.minutosOcupados(n.getId(), lunes.atStartOfDay(n.zona()).toOffsetDateTime(),
                        lunes.plusDays(7).atStartOfDay(n.zona()).toOffsetDateTime(), n.getZonaHoraria()).stream()
                .collect(Collectors.toMap(m -> m.getProfesionalId() + "|" + m.getDia(),
                        ConsultasRepository.MinutosPorDia::getMinutos));
        List<OcupacionDia> r = new ArrayList<>();
        for (var p : activos) {
            disponibles.get(p.getId()).forEach((dia, minutos) -> r.add(new OcupacionDia(dia, p.getId(), p.getNombre(),
                    ocupados.getOrDefault(p.getId() + "|" + dia, 0L), minutos)));
        }
        return r;
    }

    /** Turnos del mes que ya pasaron. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public Ausentismo ausentismo(YearMonth mes) {
        var r = rangoDelMes(mes);
        Map<String, Long> c = consultas.porEstado(sesion.negocioId(), r[0], r[1]).stream()
                .collect(Collectors.toMap(ConsultasRepository.Conteo::getEstado, ConsultasRepository.Conteo::getCantidad));
        long atendidos = c.getOrDefault("ATENDIDO", 0L);
        long ausentes = c.getOrDefault("AUSENTE", 0L);
        long cancelados = c.getOrDefault("CANCELADO", 0L);
        return new Ausentismo(atendidos + ausentes + cancelados, atendidos, ausentes, cancelados);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<PorServicio> porServicio(YearMonth mes) {
        var r = rangoDelMes(mes);
        return consultas.porServicio(sesion.negocioId(), r[0], r[1]).stream()
                .map(x -> new PorServicio(x.getServicio(), x.getCantidad())).toList();
    }

    /** Según el rubro: vacunas por vencer, o clientes que no vuelven hace dos meses. */
    @Transactional(readOnly = true)
    public Seguimiento seguimiento() {
        var n = negocio();
        boolean conVacunas = n.getCampos().stream().anyMatch(c -> c.clave().equals("proximaVacuna"));
        if (conVacunas) {
            return new Seguimiento("VACUNAS", consultas.vacunasPorVencer(n.getId(), hoy(n).plusDays(30).toString()).stream()
                    .map(v -> new SeguimientoItem(v.getClienteId(), v.getAtendido() + " (" + v.getCliente() + ")",
                            v.getTelefono(), v.getFecha())).toList());
        }
        return new Seguimiento("NO_VUELVEN", consultas.clientesQueNoVuelven(n.getId(),
                        OffsetDateTime.now(reloj).minusMonths(2), n.getZonaHoraria()).stream()
                .map(c -> new SeguimientoItem(c.getClienteId(), c.getCliente(), c.getTelefono(), c.getUltima())).toList());
    }

    private OffsetDateTime[] rangoDelMes(YearMonth mes) {
        var n = negocio();
        var m = mes == null ? YearMonth.from(hoy(n)) : mes;
        return new OffsetDateTime[]{m.atDay(1).atStartOfDay(n.zona()).toOffsetDateTime(),
                m.plusMonths(1).atDay(1).atStartOfDay(n.zona()).toOffsetDateTime()};
    }

    private Negocio negocio() { return negocios.findById(sesion.negocioId()).orElseThrow(); }

    private LocalDate hoy(Negocio n) { return LocalDate.ofInstant(reloj.instant(), n.zona()); }
}
