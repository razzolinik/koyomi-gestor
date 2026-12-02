package com.kiki.turnos.turno;

/** Eventos del patrón Observer. Quien los publica no sabe quién los escucha. */
public final class EventosTurno {
    private EventosTurno() {}

    public sealed interface EventoTurno {
        Turno turno();
    }
    public record TurnoCreado(Turno turno) implements EventoTurno {}
    public record TurnoConfirmado(Turno turno, boolean porPago) implements EventoTurno {}
    public record TurnoReprogramado(Turno turno, java.time.OffsetDateTime inicioAnterior) implements EventoTurno {}
    public record TurnoCancelado(Turno turno, MotivoCancelacion motivo) implements EventoTurno {}
    /** Llegada, atendido, ausente o edición. */
    public record TurnoActualizado(Turno turno, String accion) implements EventoTurno {}
}
