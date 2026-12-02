package com.kiki.turnos.avisos;

import com.kiki.turnos.seguridad.Rol;
import com.kiki.turnos.seguridad.UsuarioActual;
import com.kiki.turnos.turno.EventosTurno.*;
import com.kiki.turnos.turno.MotivoCancelacion;
import com.kiki.turnos.turno.Turno;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Avisos en vivo por Server-Sent Events. Se mandan después del commit, nunca antes. */
@Service
public class AvisosService {
    public record Aviso(String tipo, Long turnoId, String texto, boolean destacado) {}
    private record Conexion(UsuarioActual usuario, SseEmitter emisor) {}

    private final List<Conexion> conexiones = new CopyOnWriteArrayList<>();

    public SseEmitter conectar(UsuarioActual u) {
        var emisor = new SseEmitter(Duration.ofMinutes(30).toMillis());
        var c = new Conexion(u, emisor);
        conexiones.add(c);
        emisor.onCompletion(() -> conexiones.remove(c));
        emisor.onTimeout(emisor::complete);
        emisor.onError(e -> conexiones.remove(c));
        enviar(c, SseEmitter.event().comment("ok"));
        return emisor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void alCambiar(EventoTurno e) {
        var t = e.turno();
        boolean online = t.getOrigen() == Turno.Origen.PUBLICO;
        var aviso = switch (e) {
            case TurnoCreado x -> new Aviso("CREADO", t.getId(), "Reserva online de " + quien(t), online);
            case TurnoConfirmado x -> new Aviso("CONFIRMADO", t.getId(), "Seña pagada: " + quien(t), x.porPago() && online);
            case TurnoReprogramado x -> new Aviso("REPROGRAMADO", t.getId(), "Turno reprogramado: " + quien(t), false);
            case TurnoCancelado x -> new Aviso("CANCELADO", t.getId(), x.motivo() == MotivoCancelacion.SENIA_VENCIDA
                    ? "Venció la seña de " + quien(t) : "Se canceló el turno de " + quien(t),
                    x.motivo() != MotivoCancelacion.NEGOCIO);
            case TurnoActualizado x -> new Aviso(x.accion(), t.getId(), "", false);
        };
        Long usuarioProfesional = t.getProfesional().getUsuarioId();
        for (var c : conexiones) {
            if (!c.usuario().negocioId().equals(t.getNegocioId())) continue;
            if (c.usuario().rol() == Rol.PROFESIONAL && !c.usuario().id().equals(usuarioProfesional)) continue;
            enviar(c, SseEmitter.event().name("turno").data(aviso));
        }
    }

    /** Latido: mantiene viva la conexión a través de proxies y detecta las cortadas. */
    @Scheduled(fixedRate = 25_000)
    void latido() {
        for (var c : conexiones) enviar(c, SseEmitter.event().comment("."));
    }

    private void enviar(Conexion c, SseEmitter.SseEventBuilder e) {
        try {
            c.emisor().send(e);
        } catch (IOException | IllegalStateException ex) {
            conexiones.remove(c);
        }
    }

    private static String quien(Turno t) {
        return t.getAtendido() == null ? t.getCliente().getNombre()
                : t.getAtendido().getNombre() + " (" + t.getCliente().getNombre() + ")";
    }
}
