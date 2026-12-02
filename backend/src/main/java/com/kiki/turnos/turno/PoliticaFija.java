package com.kiki.turnos.turno;

import com.kiki.turnos.negocio.Negocio;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Horarios fijos cada X minutos desde que abre (9:00, 9:30, 10:00...). */
@Component
class PoliticaFija implements PoliticaDisponibilidad {
    @Override
    public Negocio.Politica tipo() { return Negocio.Politica.FIJA; }

    @Override
    public List<Instant> inicios(Tramo franja, List<Tramo> ocupados, Duration duracion, Duration margen,
                                 Duration intervalo) {
        List<Instant> r = new ArrayList<>();
        for (Instant i = franja.desde(); !i.plus(duracion).isAfter(franja.hasta()); i = i.plus(intervalo)) {
            var conMargen = new Tramo(i, i.plus(duracion).plus(margen));
            if (ocupados.stream().noneMatch(conMargen::seCruza)) r.add(i);
        }
        return r;
    }
}
