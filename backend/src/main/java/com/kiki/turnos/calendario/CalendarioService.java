package com.kiki.turnos.calendario;

import com.kiki.turnos.comun.ApiException;
import com.kiki.turnos.equipo.ProfesionalRepository;
import com.kiki.turnos.negocio.*;
import com.kiki.turnos.seguridad.Sesion;
import com.kiki.turnos.turno.*;
import lombok.RequiredArgsConstructor;
import net.fortuna.ical4j.model.Calendar;
import net.fortuna.ical4j.model.component.VEvent;
import net.fortuna.ical4j.model.property.Description;
import net.fortuna.ical4j.model.property.Location;
import net.fortuna.ical4j.model.property.ProdId;
import net.fortuna.ical4j.model.property.Uid;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CalendarioService {
    private final TurnoRepository turnos;
    private final ProfesionalRepository profesionales;
    private final NegocioRepository negocios;
    private final Sesion sesion;
    private final Clock reloj;

    /** Agenda de un profesional: de una semana atrás a tres meses adelante. */
    @Transactional(readOnly = true)
    public String delProfesional(Long profesionalId) {
        var p = profesionales.findByIdAndNegocioId(profesionalId, sesion.negocioId())
                .filter(x -> !sesion.esProfesional() || sesion.usuario().id().equals(x.getUsuarioId()))
                .orElseThrow(() -> ApiException.noEncontrado("El profesional no existe"));
        var ahora = OffsetDateTime.now(reloj);
        var n = negocios.findById(p.getNegocioId()).orElseThrow();
        var lista = turnos.agenda(p.getNegocioId(), ahora.minus(Duration.ofDays(7)), ahora.plus(Duration.ofDays(92)))
                .stream().filter(t -> t.getProfesional().getId().equals(p.getId()) && t.getEstado().ocupaHorario())
                .toList();
        return armar(n, lista, false);
    }

    @Transactional(readOnly = true)
    public String delTurno(Long id) {
        var t = turnos.buscar(id, sesion.negocioId())
                .filter(x -> !sesion.esProfesional() || sesion.usuario().id().equals(x.getProfesional().getUsuarioId()))
                .orElseThrow(() -> ApiException.noEncontrado("El turno no existe"));
        return armar(negocios.findById(t.getNegocioId()).orElseThrow(), List.of(t), true);
    }

    @Transactional(readOnly = true)
    public String deLaReserva(String token) {
        var t = turnos.buscarPorToken(token).orElseThrow(() -> ApiException.noEncontrado("La reserva no existe"));
        return armar(negocios.findById(t.getNegocioId()).orElseThrow(), List.of(t), true);
    }

    /** Para el cliente no van las notas internas. */
    private static String armar(Negocio n, List<Turno> lista, boolean paraCliente) {
        var cal = new Calendar().withProdId("-//turnos//ES").withDefaults().getFluentTarget();
        for (var t : lista) {
            String titulo = paraCliente
                    ? "%s en %s".formatted(t.getServicio().getNombre(), n.getNombre())
                    : "%s - %s".formatted(t.getServicio().getNombre(), t.aQuien());
            var e = new VEvent(t.getInicio().toInstant(), t.getFin().toInstant(), titulo);
            e.add(new Uid("turno-" + t.getId() + "@turnos"));
            e.add(new Location(n.getNombre()));
            e.add(new Description(paraCliente
                    ? "Con " + t.getProfesional().getNombre()
                    : t.getCliente().getNombre() + " " + t.getCliente().getTelefono()
                            + (t.getNotas() == null ? "" : "\n" + t.getNotas())));
            cal.add(e);
        }
        return cal.toString();
    }
}
