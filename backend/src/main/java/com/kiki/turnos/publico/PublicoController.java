package com.kiki.turnos.publico;

import com.kiki.turnos.pago.PagoService;
import com.kiki.turnos.publico.PublicoDtos.*;
import com.kiki.turnos.seguridad.LimitadorIntentos;
import com.kiki.turnos.seguridad.VerificadorCaptcha;
import com.kiki.turnos.turno.AgendaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/publico")
@RequiredArgsConstructor
public class PublicoController {
    private final ReservaPublicaService reservas;
    private final PagoService pagos;
    private final VerificadorCaptcha captcha;
    private final LimitadorIntentos limite;

    @GetMapping("/negocios/{slug}")
    NegocioPublico ver(@PathVariable String slug) { return reservas.ver(slug); }

    @GetMapping("/negocios/{slug}/disponibilidad")
    List<AgendaService.Hueco> disponibilidad(
            @PathVariable String slug, @RequestParam Long servicioId, @RequestParam(required = false) Long profesionalId,
            @RequestParam LocalDate desde, @RequestParam LocalDate hasta, HttpServletRequest req) {
        limite.exigir("disponibilidad", req.getRemoteAddr(), 120, Duration.ofMinutes(1));
        return reservas.disponibilidad(slug, servicioId, profesionalId, desde, hasta);
    }

    @PostMapping("/negocios/{slug}/reservas")
    ReservaCreada reservar(@PathVariable String slug, @Valid @RequestBody ReservaRequest r, HttpServletRequest req) {
        limite.exigir("reserva", req.getRemoteAddr(), 8, Duration.ofMinutes(10));
        captcha.exigir(r.captcha(), req.getRemoteAddr());
        return reservas.reservar(slug, r);
    }

    @GetMapping("/reservas/{token}")
    ReservaResponse verReserva(@PathVariable String token) { return reservas.verReserva(token); }

    @PostMapping("/reservas/{token}/pago")
    LinkPago pagar(@PathVariable String token, HttpServletRequest req) {
        limite.exigir("pago", req.getRemoteAddr(), 20, Duration.ofMinutes(10));
        return new LinkPago(pagos.linkDePago(token));
    }

    @PostMapping("/reservas/{token}/cancelar")
    ReservaResponse cancelar(@PathVariable String token) { return reservas.cancelar(token); }
}
