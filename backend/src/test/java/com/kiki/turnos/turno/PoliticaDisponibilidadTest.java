package com.kiki.turnos.turno;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PoliticaDisponibilidadTest {
    private static final Duration MEDIA = Duration.ofMinutes(30);

    private static Instant a(String hora) { return Instant.parse("2026-12-10T" + LocalTime.parse(hora) + ":00Z"); }
    private static Tramo tramo(String d, String h) { return new Tramo(a(d), a(h)); }

    @Test
    void fijaOfreceCadaIntervaloYSalteaLoOcupado() {
        var r = new PoliticaFija().inicios(tramo("09:00", "11:00"), List.of(tramo("09:30", "10:00")), MEDIA,
                Duration.ZERO, MEDIA);
        assertThat(r).containsExactly(a("09:00"), a("10:00"), a("10:30"));
    }

    @Test
    void segunDuracionPegaElSiguienteAlFinalDelOcupado() {
        var r = new PoliticaSegunDuracion().inicios(tramo("09:00", "11:00"), List.of(tramo("09:30", "09:50")), MEDIA,
                Duration.ZERO, MEDIA);
        assertThat(r).containsExactly(a("09:00"), a("09:50"), a("10:20"));
    }

    @Test
    void elMargenSeparaPeroNoCuentaParaElCierre() {
        var r = new PoliticaSegunDuracion().inicios(tramo("09:00", "10:10"), List.of(), MEDIA,
                Duration.ofMinutes(10), MEDIA);
        assertThat(r).containsExactly(a("09:00"), a("09:40"));
    }

    @Test
    void sinLugarNoOfreceNada() {
        assertThat(new PoliticaFija().inicios(tramo("09:00", "09:20"), List.of(), MEDIA, Duration.ZERO, MEDIA)).isEmpty();
    }
}
