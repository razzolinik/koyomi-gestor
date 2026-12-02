package com.kiki.turnos.negocio;

import com.kiki.turnos.negocio.NegocioDtos.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class NegocioController {
    private final NegocioService servicio;
    private final PresetRubroFactory presets;

    @GetMapping("/presets")
    List<PresetRubro> presets() { return presets.todos(); }

    @GetMapping("/negocio")
    NegocioResponse ver() { return servicio.ver(); }

    @PutMapping("/negocio")
    NegocioResponse datos(@Valid @RequestBody DatosRequest r) { return servicio.datos(r); }

    @PutMapping("/negocio/reserva")
    NegocioResponse reserva(@Valid @RequestBody ReservaRequest r) { return servicio.reserva(r); }

    @PutMapping("/negocio/recordatorios")
    NegocioResponse recordatorios(@Valid @RequestBody RecordatoriosRequest r) { return servicio.recordatorios(r); }

    @PutMapping("/negocio/rubro")
    NegocioResponse rubro(@Valid @RequestBody RubroRequest r) { return servicio.rubro(r); }

    @PostMapping("/negocio/finalizar")
    NegocioResponse finalizar() { return servicio.finalizarConfiguracion(); }
}
