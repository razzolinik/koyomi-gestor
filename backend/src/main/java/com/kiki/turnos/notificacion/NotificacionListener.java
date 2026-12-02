package com.kiki.turnos.notificacion;

import com.kiki.turnos.negocio.Negocio;
import com.kiki.turnos.negocio.NegocioRepository;
import com.kiki.turnos.notificacion.Notificacion.Tipo;
import com.kiki.turnos.turno.EstadoTurno;
import com.kiki.turnos.turno.EventosTurno.*;
import com.kiki.turnos.turno.Turno;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Observer + outbox. @EventListener (y no AFTER_COMMIT) a propósito: corre en la misma
 * transacción que el turno, así que se guardan los dos o no se guarda ninguno.
 */
@Component
class NotificacionListener {
    private static final Set<Tipo> RECORDATORIOS = EnumSet.of(Tipo.RECORDATORIO_24H, Tipo.RECORDATORIO_2H);
    private static final Set<Tipo> CALENDARIO =
            EnumSet.of(Tipo.CALENDARIO_CREAR, Tipo.CALENDARIO_MOVER, Tipo.CALENDARIO_BORRAR);
    private static final DateTimeFormatter CUANDO =
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'a las' HH:mm", Locale.forLanguageTag("es-AR"));

    private final NotificacionRepository repo;
    private final NegocioRepository negocios;
    private final Map<Negocio.Canal, CanalNotificacion> canales;
    private final Clock reloj;

    NotificacionListener(NotificacionRepository repo, NegocioRepository negocios, List<CanalNotificacion> canales,
                         Clock reloj) {
        this.repo = repo;
        this.negocios = negocios;
        this.canales = canales.stream().collect(Collectors.toMap(CanalNotificacion::tipo, c -> c));
        this.reloj = reloj;
    }

    @EventListener
    void alCambiar(EventoTurno e) {
        Turno t = e.turno();
        Negocio n = negocios.findById(t.getNegocioId()).orElseThrow();
        boolean confirmado = t.getEstado() == EstadoTurno.CONFIRMADO;
        switch (e) {
            case TurnoCreado x -> {
                if (confirmado) programar(n, t, Tipo.CALENDARIO_CREAR);
            }
            case TurnoConfirmado x -> programar(n, t, Tipo.CALENDARIO_CREAR);
            case TurnoReprogramado x -> {
                cancelar(t, RECORDATORIOS);
                if (confirmado) programar(n, t, Tipo.CALENDARIO_MOVER);
            }
            case TurnoCancelado x -> {
                cancelar(t, RECORDATORIOS);
                calendario(n, t, Tipo.CALENDARIO_BORRAR);
            }
            case TurnoActualizado x -> {
                if (!t.getEstado().ocupaHorario()) cancelar(t, RECORDATORIOS);
            }
        }
    }

    private void programar(Negocio n, Turno t, Tipo tareaCalendario) {
        if (n.isRecordatoriosActivos() && t.getCliente().isAceptaWhatsapp()) {
            if (n.isRecordatorio24h()) recordatorio(n, t, Tipo.RECORDATORIO_24H, Duration.ofHours(24));
            if (n.isRecordatorio2h()) recordatorio(n, t, Tipo.RECORDATORIO_2H, Duration.ofHours(2));
        }
        calendario(n, t, tareaCalendario);
    }

    private void recordatorio(Negocio n, Turno t, Tipo tipo, Duration antes) {
        var cuando = t.getInicio().minus(antes);
        if (cuando.isBefore(OffsetDateTime.now(reloj))) return; // se sacó sobre la hora: ya no tiene sentido
        var canal = canales.get(n.getCanal());
        var texto = CUANDO.format(t.getInicio().atZoneSameInstant(n.zona()));
        var notif = nueva(t, tipo, Notificacion.Canal.valueOf(n.getCanal().name()), cuando);
        notif.setDestino(canal.destino(t));
        notif.setMensaje(canal.mensaje(n, t, texto));
        notif.setDatos(new HashMap<>(canal.datos(n, t, texto)));
        repo.save(notif);
    }

    private void calendario(Negocio n, Turno t, Tipo tipo) {
        if (!n.isGoogleCalendar()) return;
        boolean habiaAlgo = repo.findByNegocioIdAndTurnoIdOrderById(t.getNegocioId(), t.getId()).stream()
                .anyMatch(x -> CALENDARIO.contains(x.getTipo()) && x.getEstado() != Notificacion.Estado.CANCELADO);
        if (tipo == Tipo.CALENDARIO_BORRAR && !habiaAlgo) return;
        if (tipo == Tipo.CALENDARIO_MOVER && !habiaAlgo) tipo = Tipo.CALENDARIO_CREAR;
        var notif = nueva(t, tipo, Notificacion.Canal.GOOGLE_CALENDAR, OffsetDateTime.now(reloj));
        notif.setDatos(new HashMap<>(Map.of(
                "eventoId", "turno%08d".formatted(t.getId()), // válido como id de evento en Google
                "titulo", t.getServicio().getNombre() + " - " + t.aQuien(),
                "profesional", t.getProfesional().getNombre(),
                "inicio", t.getInicio().toInstant().toString(),
                "fin", t.getFin().toInstant().toString(),
                "zona", n.getZonaHoraria())));
        repo.save(notif);
    }

    private void cancelar(Turno t, Set<Tipo> tipos) { repo.cancelarPendientes(t.getNegocioId(), t.getId(), tipos); }

    private Notificacion nueva(Turno t, Tipo tipo, Notificacion.Canal canal, OffsetDateTime cuando) {
        var notif = new Notificacion();
        notif.setNegocioId(t.getNegocioId());
        notif.setTurnoId(t.getId());
        notif.setTipo(tipo);
        notif.setCanal(canal);
        notif.setEnviarEn(cuando);
        notif.setCreadoEn(OffsetDateTime.now(reloj));
        return notif;
    }
}
