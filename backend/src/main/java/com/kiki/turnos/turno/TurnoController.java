package com.kiki.turnos.turno;

import com.kiki.turnos.pago.MedioPago;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TurnoController {
    public record ReprogramarRequest(@NotNull OffsetDateTime inicio, @NotNull Long profesionalId) {}
    public record CancelarRequest(@NotNull MotivoCancelacion motivo) {}
    public record SeniaRequest(@NotNull MedioPago medio) {}
    public record NotasRequest(@Size(max = 2000) String notas) {}

    private final TurnoService servicio;

    @GetMapping("/agenda")
    List<TurnoResponse> agenda(@RequestParam OffsetDateTime desde, @RequestParam OffsetDateTime hasta) {
        return servicio.agenda(desde, hasta);
    }

    @GetMapping("/turnos/{id}")
    TurnoResponse ver(@PathVariable Long id) { return servicio.ver(id); }

    @PostMapping("/turnos")
    TurnoResponse crear(@Valid @RequestBody TurnoRequest r) { return servicio.crear(r); }

    @PostMapping("/turnos/{id}/reprogramar")
    TurnoResponse reprogramar(@PathVariable Long id, @Valid @RequestBody ReprogramarRequest r) {
        return servicio.reprogramar(id, r.inicio(), r.profesionalId());
    }

    @PostMapping("/turnos/{id}/llegada")
    TurnoResponse llegada(@PathVariable Long id) { return servicio.marcarLlegada(id); }

    @PostMapping("/turnos/{id}/confirmar")
    TurnoResponse confirmar(@PathVariable Long id) { return servicio.confirmar(id); }

    @PostMapping("/turnos/{id}/atender")
    TurnoResponse atender(@PathVariable Long id) { return servicio.atender(id); }

    @PostMapping("/turnos/{id}/ausente")
    TurnoResponse ausente(@PathVariable Long id) { return servicio.marcarAusente(id); }

    @PostMapping("/turnos/{id}/cancelar")
    TurnoResponse cancelar(@PathVariable Long id, @Valid @RequestBody CancelarRequest r) {
        return servicio.cancelar(id, r.motivo());
    }

    @PostMapping("/turnos/{id}/senia")
    TurnoResponse senia(@PathVariable Long id, @Valid @RequestBody SeniaRequest r) {
        return servicio.cobrarSenia(id, r.medio());
    }

    @PutMapping("/turnos/{id}/notas")
    TurnoResponse notas(@PathVariable Long id, @Valid @RequestBody NotasRequest r) {
        return servicio.editarNotas(id, r.notas());
    }
}
