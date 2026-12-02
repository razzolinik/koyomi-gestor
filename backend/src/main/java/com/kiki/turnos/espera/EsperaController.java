package com.kiki.turnos.espera;

import com.kiki.turnos.espera.EsperaService.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/lista-espera")
@RequiredArgsConstructor
public class EsperaController {
    private final EsperaService servicio;

    @GetMapping
    List<EsperaResponse> listar() { return servicio.listar(); }

    @PostMapping
    EsperaResponse anotar(@Valid @RequestBody EsperaRequest r) { return servicio.anotar(r); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void quitar(@PathVariable Long id) { servicio.quitar(id); }

    @GetMapping("/sugerencias")
    List<EsperaResponse> sugerencias(@RequestParam Long turnoId) { return servicio.sugerencias(turnoId); }
}
