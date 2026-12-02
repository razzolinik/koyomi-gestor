package com.kiki.turnos.turno;

import com.kiki.turnos.negocio.Negocio;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** Strategy: cómo se reparten los horarios que se ofrecen dentro de una franja de atención. */
public interface PoliticaDisponibilidad {
    Negocio.Politica tipo();

    /** @param ocupados turnos (con su margen) y cierres, en cualquier orden */
    List<Instant> inicios(Tramo franja, List<Tramo> ocupados, Duration duracion, Duration margen, Duration intervalo);
}
