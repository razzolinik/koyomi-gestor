package com.kiki.turnos.pago;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class PagoTareas {
    private final PagoService pagos;

    @Scheduled(initialDelayString = "${app.tareas.inicio:20000}", fixedDelay = 30_000)
    void vencer() { pagos.vencerSenias(); }

    @Scheduled(initialDelayString = "${app.tareas.inicio:20000}", fixedDelay = 120_000)
    void devolver() { pagos.ejecutarDevoluciones(); }
}
