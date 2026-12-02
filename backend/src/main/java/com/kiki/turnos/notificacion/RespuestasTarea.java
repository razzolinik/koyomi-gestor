package com.kiki.turnos.notificacion;

import com.kiki.turnos.pago.EstadoSenia;
import com.kiki.turnos.pago.PagoRepository;
import com.kiki.turnos.turno.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Cuando el cliente contesta "Confirmo" o "Cancelo", n8n lo anota en notificacion.respuesta
 * y esta tarea lo aplica. Así n8n nunca toca la API ni la tabla de turnos.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RespuestasTarea {
    private final NotificacionRepository repo;
    private final TurnoRepository turnos;
    private final PagoRepository pagos;
    private final CicloTurnoService ciclo;
    private final TransactionTemplate tx;
    private final Clock reloj;

    @Scheduled(initialDelayString = "${app.tareas.inicio:20000}", fixedDelay = 60_000)
    public void procesar() {
        for (Long id : repo.conRespuestaSinProcesar()) {
            try {
                tx.executeWithoutResult(s -> aplicar(repo.findById(id).orElseThrow()));
            } catch (RuntimeException e) {
                log.error("No se pudo aplicar la respuesta {}", id, e);
            }
        }
    }

    private void aplicar(Notificacion n) {
        n.setRespuestaProcesadaEn(OffsetDateTime.now(reloj));
        turnos.buscar(n.getTurnoId(), n.getNegocioId())
                .filter(t -> t.getEstado().ocupaHorario() && t.getInicio().isAfter(OffsetDateTime.now(reloj)))
                .ifPresent(t -> {
                    if (n.getRespuesta() == Notificacion.Respuesta.CANCELO) {
                        ciclo.cancelar(t, MotivoCancelacion.CLIENTE);
                    } else if (t.getEstado() == EstadoTurno.PENDIENTE && !debeSenia(t)) {
                        ciclo.confirmar(t, false);
                    }
                });
    }

    private boolean debeSenia(Turno t) {
        return pagos.deTurnos(t.getNegocioId(), List.of(t.getId())).stream()
                .anyMatch(p -> p.getEstado() == EstadoSenia.PENDIENTE);
    }
}
