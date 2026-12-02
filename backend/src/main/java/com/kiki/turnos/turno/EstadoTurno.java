package com.kiki.turnos.turno;

import com.kiki.turnos.comun.ApiException;

/**
 * Patrón State: cada estado sabe a qué otros puede pasar. Una transición que no está
 * definida no existe y se rechaza antes de llegar a la base.
 */
public enum EstadoTurno {
    PENDIENTE {
        @Override public EstadoTurno confirmar() { return CONFIRMADO; }
        @Override public EstadoTurno cancelar() { return CANCELADO; }
    },
    CONFIRMADO {
        @Override public EstadoTurno atender() { return ATENDIDO; }
        @Override public EstadoTurno marcarAusente() { return AUSENTE; }
        @Override public EstadoTurno cancelar() { return CANCELADO; }
    },
    ATENDIDO,
    AUSENTE,
    CANCELADO;

    public EstadoTurno confirmar() { throw rechazar("confirmar"); }
    public EstadoTurno atender() { throw rechazar("marcar como atendido"); }
    public EstadoTurno marcarAusente() { throw rechazar("marcar como ausente"); }
    public EstadoTurno cancelar() { throw rechazar("cancelar"); }

    /** Solo pendiente y confirmado ocupan el horario (igual que el WHERE de la restricción). */
    public boolean ocupaHorario() { return this == PENDIENTE || this == CONFIRMADO; }

    private ApiException rechazar(String accion) {
        return ApiException.conflicto("TRANSICION_INVALIDA",
                "No se puede %s un turno %s".formatted(accion, name().toLowerCase()));
    }
}
