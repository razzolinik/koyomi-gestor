package com.kiki.turnos.turno;

import com.kiki.turnos.equipo.Servicio;
import com.kiki.turnos.pago.Pago;
import com.kiki.turnos.pago.SeniaService;
import com.kiki.turnos.turno.EventosTurno.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;

/**
 * Cambios de estado de un turno y sus efectos. No mira permisos: lo usan TurnoService (que sí
 * los exige), la reserva pública, el webhook de pagos y las tareas programadas.
 */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class CicloTurnoService {
    private final TurnoRepository turnos;
    private final SeniaService senias;
    private final ApplicationEventPublisher eventos;
    private final Clock reloj;

    /** Guarda el turno y, si hace falta, su seña. La base rechaza acá mismo el hueco ocupado. */
    public Pago crear(Turno t, boolean pideSenia, OffsetDateTime venceSenia) {
        Servicio s = t.getServicio();
        boolean conSenia = pideSenia && s.isPideSenia();
        t.setCreadoEn(OffsetDateTime.now(reloj));
        if (!conSenia) t.confirmar();
        turnos.saveAndFlush(t);
        Pago p = conSenia ? senias.crearPendiente(t, s.montoSenia(), venceSenia) : null;
        eventos.publishEvent(new TurnoCreado(t));
        return p;
    }

    public void confirmar(Turno t, boolean porPago) {
        t.confirmar();
        turnos.saveAndFlush(t);
        eventos.publishEvent(new TurnoConfirmado(t, porPago));
    }

    public void cancelar(Turno t, MotivoCancelacion motivo) {
        var ahora = OffsetDateTime.now(reloj);
        t.cancelar(ahora);
        senias.resolverPorCancelacion(t, motivo, ahora);
        turnos.saveAndFlush(t);
        eventos.publishEvent(new TurnoCancelado(t, motivo));
    }
}
