package com.kiki.turnos.turno;

import java.time.Duration;
import java.time.Instant;

/** Intervalo [desde, hasta). */
public record Tramo(Instant desde, Instant hasta) {
    public boolean seCruza(Tramo otro) { return desde.isBefore(otro.hasta) && otro.desde.isBefore(hasta); }
    public Duration duracion() { return Duration.between(desde, hasta); }
}
