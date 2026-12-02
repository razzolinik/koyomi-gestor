package com.kiki.turnos;

import com.kiki.turnos.comun.ApiException;
import com.kiki.turnos.turno.EstadoTurno;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.kiki.turnos.turno.EstadoTurno.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** El diagrama de estados, escrito como test. */
class EstadoTurnoTest {
    @Test
    void transicionesDibujadas() {
        assertThat(PENDIENTE.confirmar()).isEqualTo(CONFIRMADO);
        assertThat(PENDIENTE.cancelar()).isEqualTo(CANCELADO);
        assertThat(CONFIRMADO.atender()).isEqualTo(ATENDIDO);
        assertThat(CONFIRMADO.marcarAusente()).isEqualTo(AUSENTE);
        assertThat(CONFIRMADO.cancelar()).isEqualTo(CANCELADO);
    }

    @Test
    void pendienteNoSePuedeAtender() {
        assertThatThrownBy(PENDIENTE::atender).isInstanceOf(ApiException.class);
        assertThatThrownBy(PENDIENTE::marcarAusente).isInstanceOf(ApiException.class);
        assertThatThrownBy(CONFIRMADO::confirmar).isInstanceOf(ApiException.class);
    }

    @ParameterizedTest
    @EnumSource(names = {"ATENDIDO", "AUSENTE", "CANCELADO"})
    void losFinalesNoTienenSalida(EstadoTurno e) {
        assertThat(e.ocupaHorario()).isFalse();
        assertThatThrownBy(e::confirmar).isInstanceOf(ApiException.class);
        assertThatThrownBy(e::atender).isInstanceOf(ApiException.class);
        assertThatThrownBy(e::marcarAusente).isInstanceOf(ApiException.class);
        assertThatThrownBy(e::cancelar).isInstanceOf(ApiException.class);
    }
}
