package com.kiki.turnos.turno;

import com.kiki.turnos.equipo.*;
import com.kiki.turnos.negocio.Negocio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

/** Calcula los huecos libres. Lo usan la reserva pública, los widgets y los reportes. */
@Service
public class AgendaService {
    /** Para ofrecer horarios, un turno ya atendido sigue ocupando su lugar. */
    public static final Set<EstadoTurno> OCUPAN = Collections.unmodifiableSet(
            EnumSet.of(EstadoTurno.PENDIENTE, EstadoTurno.CONFIRMADO, EstadoTurno.ATENDIDO));

    public record Hueco(Long profesionalId, OffsetDateTime inicio, OffsetDateTime fin) {}

    private final HorarioRepository horarios;
    private final BloqueoRepository bloqueos;
    private final TurnoRepository turnos;
    private final Map<Negocio.Politica, PoliticaDisponibilidad> politicas;

    public AgendaService(HorarioRepository horarios, BloqueoRepository bloqueos, TurnoRepository turnos,
                         List<PoliticaDisponibilidad> politicas) {
        this.horarios = horarios;
        this.bloqueos = bloqueos;
        this.turnos = turnos;
        this.politicas = politicas.stream().collect(Collectors.toMap(PoliticaDisponibilidad::tipo, p -> p));
    }

    /** Huecos ordenados por hora, desde un día hasta otro (inclusive), que empiecen después de 'noAntesDe'. */
    @Transactional(readOnly = true)
    public List<Hueco> huecos(Negocio n, Collection<Profesional> profesionales, Duration duracion, Duration margen,
                              LocalDate desde, LocalDate hasta, Instant noAntesDe) {
        if (profesionales.isEmpty()) return List.of();
        var ids = profesionales.stream().map(Profesional::getId).toList();
        var zona = n.zona();
        // Un día de más para cada lado: un turno de ayer a la noche puede pisar hoy.
        var inicio = desde.minusDays(1).atStartOfDay(zona).toOffsetDateTime();
        var fin = hasta.plusDays(2).atStartOfDay(zona).toOffsetDateTime();
        var franjas = franjas(n.getId());
        var cierres = bloqueos.enRango(n.getId(), inicio, fin);
        var ocupados = turnos.ocupando(n.getId(), ids, inicio, fin, OCUPAN).stream()
                .collect(Collectors.groupingBy(t -> t.getProfesional().getId(), Collectors.mapping(
                        t -> new Tramo(t.getInicio().toInstant(),
                                t.getFin().toInstant().plus(Duration.ofMinutes(t.getServicio().getMargenMin()))),
                        Collectors.toList())));
        var politica = politicas.get(n.getPoliticaDisponibilidad());
        var intervalo = Duration.ofMinutes(n.getIntervaloMin());

        List<Hueco> r = new ArrayList<>();
        for (var dia = desde; !dia.isAfter(hasta); dia = dia.plusDays(1)) {
            for (Long id : ids) {
                var noDisponible = new ArrayList<>(ocupados.getOrDefault(id, List.of()));
                noDisponible.addAll(tramosCerrados(cierres, id));
                for (var franja : franjasDelDia(franjas, id, dia, zona)) {
                    for (var i : politica.inicios(franja, noDisponible, duracion, margen, intervalo)) {
                        if (i.isBefore(noAntesDe)) continue;
                        r.add(new Hueco(id, i.atZone(zona).toOffsetDateTime(),
                                i.plus(duracion).atZone(zona).toOffsetDateTime()));
                    }
                }
            }
        }
        r.sort(Comparator.comparing(Hueco::inicio).thenComparing(Hueco::profesionalId));
        return r;
    }

    /** Minutos de atención de un profesional en un día, sin contar los cierres. */
    @Transactional(readOnly = true)
    public Map<Long, Map<LocalDate, Long>> minutosDeAtencion(Negocio n, Collection<Long> profesionales,
                                                             LocalDate desde, LocalDate hasta) {
        var zona = n.zona();
        var franjas = franjas(n.getId());
        var cierres = bloqueos.enRango(n.getId(), desde.atStartOfDay(zona).toOffsetDateTime(),
                hasta.plusDays(1).atStartOfDay(zona).toOffsetDateTime());
        Map<Long, Map<LocalDate, Long>> r = new HashMap<>();
        for (Long id : profesionales) {
            Map<LocalDate, Long> dias = new TreeMap<>();
            for (var dia = desde; !dia.isAfter(hasta); dia = dia.plusDays(1)) {
                long minutos = 0;
                for (var f : franjasDelDia(franjas, id, dia, zona)) {
                    minutos += f.duracion().toMinutes() - cubiertos(f, tramosCerrados(cierres, id));
                }
                dias.put(dia, minutos);
            }
            r.put(id, dias);
        }
        return r;
    }

    private Map<Optional<Long>, List<Horario>> franjas(Long negocioId) {
        return horarios.findByNegocioIdOrderByDiaSemanaAscDesdeAsc(negocioId).stream()
                .collect(Collectors.groupingBy(h -> Optional.ofNullable(h.getProfesionalId())));
    }

    /** Si el profesional tiene horario propio se usa ese; si no, el del local. */
    private static List<Tramo> franjasDelDia(Map<Optional<Long>, List<Horario>> franjas, Long profesionalId,
                                             LocalDate dia, ZoneId zona) {
        var propias = franjas.get(Optional.of(profesionalId));
        var lista = propias != null ? propias : franjas.getOrDefault(Optional.<Long>empty(), List.of());
        return lista.stream().filter(h -> h.getDiaSemana() == dia.getDayOfWeek().getValue())
                .map(h -> new Tramo(dia.atTime(h.getDesde()).atZone(zona).toInstant(),
                        dia.atTime(h.getHasta()).atZone(zona).toInstant()))
                .filter(t -> t.desde().isBefore(t.hasta()))
                .toList();
    }

    private static List<Tramo> tramosCerrados(List<Bloqueo> cierres, Long profesionalId) {
        return cierres.stream()
                .filter(b -> b.getProfesionalId() == null || b.getProfesionalId().equals(profesionalId))
                .map(b -> new Tramo(b.getInicio().toInstant(), b.getFin().toInstant())).toList();
    }

    /** Minutos de la franja tapados por los cierres, sin contar dos veces los que se pisan. */
    private static long cubiertos(Tramo franja, List<Tramo> cierres) {
        long total = 0;
        Instant cursor = franja.desde();
        for (var c : cierres.stream().filter(franja::seCruza).sorted(Comparator.comparing(Tramo::desde)).toList()) {
            var desde = c.desde().isAfter(cursor) ? c.desde() : cursor;
            var hasta = c.hasta().isBefore(franja.hasta()) ? c.hasta() : franja.hasta();
            if (desde.isBefore(hasta)) {
                total += Duration.between(desde, hasta).toMinutes();
                cursor = hasta;
            }
        }
        return total;
    }
}
