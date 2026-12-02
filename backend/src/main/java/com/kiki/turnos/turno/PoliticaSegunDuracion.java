package com.kiki.turnos.turno;

import com.kiki.turnos.negocio.Negocio;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Un turno pegado al anterior, según lo que dura el servicio: no deja huecos muertos. */
@Component
class PoliticaSegunDuracion implements PoliticaDisponibilidad {
    @Override
    public Negocio.Politica tipo() { return Negocio.Politica.DURACION; }

    @Override
    public List<Instant> inicios(Tramo franja, List<Tramo> ocupados, Duration duracion, Duration margen,
                                 Duration intervalo) {
        List<Instant> r = new ArrayList<>();
        Instant i = franja.desde();
        while (!i.plus(duracion).isAfter(franja.hasta())) {
            var conMargen = new Tramo(i, i.plus(duracion).plus(margen));
            var choque = ocupados.stream().filter(conMargen::seCruza).max(Comparator.comparing(Tramo::hasta));
            if (choque.isPresent()) {
                i = choque.get().hasta();
            } else {
                r.add(i);
                i = conMargen.hasta();
            }
        }
        return r;
    }
}
