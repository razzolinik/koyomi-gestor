package com.kiki.turnos.equipo;

import com.kiki.turnos.equipo.EquipoDtos.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class EquipoController {
    private final EquipoService servicio;

    @GetMapping("/profesionales")
    List<ProfesionalResponse> profesionales() { return servicio.profesionales(); }

    @PostMapping("/profesionales")
    ProfesionalResponse crear(@Valid @RequestBody ProfesionalRequest r) { return servicio.crearProfesional(r); }

    @PutMapping("/profesionales/{id}")
    ProfesionalResponse editar(@PathVariable Long id, @Valid @RequestBody ProfesionalRequest r) {
        return servicio.editarProfesional(id, r);
    }

    @GetMapping("/servicios")
    List<ServicioResponse> servicios() { return servicio.servicios(); }

    @PostMapping("/servicios")
    ServicioResponse crear(@Valid @RequestBody ServicioRequest r) { return servicio.crearServicio(r); }

    @PutMapping("/servicios/{id}")
    ServicioResponse editar(@PathVariable Long id, @Valid @RequestBody ServicioRequest r) {
        return servicio.editarServicio(id, r);
    }

    @GetMapping("/horarios")
    List<HorarioResponse> horarios() { return servicio.horarios(); }

    @PutMapping("/horarios")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void horarios(@RequestParam(required = false) Long profesionalId, @Valid @RequestBody HorariosRequest r) {
        servicio.guardarHorarios(profesionalId, r);
    }

    @GetMapping("/bloqueos")
    List<BloqueoResponse> bloqueos(@RequestParam OffsetDateTime desde, @RequestParam OffsetDateTime hasta) {
        return servicio.bloqueos(desde, hasta);
    }

    @PostMapping("/bloqueos")
    BloqueoResponse bloquear(@Valid @RequestBody BloqueoRequest r) { return servicio.crearBloqueo(r); }

    @DeleteMapping("/bloqueos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void desbloquear(@PathVariable Long id) { servicio.borrarBloqueo(id); }
}
