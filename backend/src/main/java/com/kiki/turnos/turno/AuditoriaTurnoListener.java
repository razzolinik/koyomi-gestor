package com.kiki.turnos.turno;

import com.kiki.turnos.auditoria.AuditoriaService;
import com.kiki.turnos.turno.EventosTurno.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
class AuditoriaTurnoListener {
    private final AuditoriaService auditoria;

    @EventListener
    void alCambiar(EventoTurno e) {
        var t = e.turno();
        String accion = switch (e) {
            case TurnoCreado x -> "CREAR";
            case TurnoConfirmado x -> "CONFIRMAR";
            case TurnoReprogramado x -> "REPROGRAMAR";
            case TurnoCancelado x -> "CANCELAR";
            case TurnoActualizado x -> x.accion();
        };
        Map<String, Object> detalle = switch (e) {
            case TurnoCreado x -> Map.of("inicio", t.getInicio().toString(), "origen", t.getOrigen().name());
            case TurnoConfirmado x -> Map.of("porPago", x.porPago());
            case TurnoReprogramado x -> Map.of("antes", x.inicioAnterior().toString(),
                    "despues", t.getInicio().toString(), "profesionalId", t.getProfesional().getId());
            case TurnoCancelado x -> Map.of("motivo", x.motivo().name());
            case TurnoActualizado x -> Map.of();
        };
        auditoria.registrar(t.getNegocioId(), "turno", t.getId(), accion, detalle);
    }
}
