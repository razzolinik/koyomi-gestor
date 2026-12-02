package com.kiki.turnos.seguridad;

import com.kiki.turnos.comun.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Límite por ventana fija, en memoria. Alcanza para una instancia; con varias va a Redis. */
@Component
@RequiredArgsConstructor
public class LimitadorIntentos {
    private record Ventana(long vence, int usos) {}

    private final Map<String, Ventana> ventanas = new ConcurrentHashMap<>();
    private final Clock reloj;

    public void exigir(String accion, String clave, int maximo, Duration ventana) {
        long ahora = reloj.millis();
        var v = ventanas.compute(accion + "|" + clave, (k, previa) ->
                previa == null || previa.vence <= ahora
                        ? new Ventana(ahora + ventana.toMillis(), 1)
                        : new Ventana(previa.vence, previa.usos + 1));
        if (v.usos > maximo) {
            throw ApiException.demasiadosIntentos("Demasiados intentos. Esperá unos minutos y probá de nuevo");
        }
    }

    @Scheduled(fixedDelay = 300_000)
    void limpiar() {
        long ahora = reloj.millis();
        ventanas.values().removeIf(v -> v.vence <= ahora);
    }

    public void reiniciar() { ventanas.clear(); }
}
