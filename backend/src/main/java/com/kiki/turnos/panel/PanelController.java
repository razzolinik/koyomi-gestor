package com.kiki.turnos.panel;

import com.kiki.turnos.panel.PanelService.Nota;
import com.kiki.turnos.panel.WidgetService.*;
import com.kiki.turnos.turno.TurnoResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PanelController {
    public record PanelRequest(@NotNull @Size(max = 30) List<@Valid Pieza> disposicion) {}
    public record NotaRequest(@NotBlank @Size(max = 400) String texto) {}

    private final PanelService panel;
    private final WidgetService widgets;

    @GetMapping("/panel")
    List<Pieza> ver() { return panel.ver(); }

    @PutMapping("/panel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void guardar(@Valid @RequestBody PanelRequest r) { panel.guardar(r.disposicion()); }

    @DeleteMapping("/panel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void restablecer() { panel.restablecer(); }

    @GetMapping("/widgets/turnos-hoy")
    List<TurnoResponse> turnosHoy() { return widgets.turnosDeHoy(); }

    @GetMapping("/widgets/sala-espera")
    List<TurnoResponse> salaEspera() { return widgets.salaDeEspera(); }

    @GetMapping("/widgets/proximo-turno")
    ResponseEntity<TurnoResponse> proximo() {
        return widgets.proximoTurno().map(ResponseEntity::ok).orElse(ResponseEntity.noContent().build());
    }

    @GetMapping("/widgets/huecos-libres")
    List<HuecoLibre> huecos(@RequestParam(required = false) Long servicioId) { return widgets.huecosLibres(servicioId); }

    @GetMapping("/widgets/senias-pendientes")
    List<SeniaPendiente> senias() { return widgets.seniasPendientes(); }

    @GetMapping("/widgets/recordatorios")
    Recordatorios recordatorios() { return widgets.recordatorios(); }

    @GetMapping("/widgets/ocupacion")
    List<OcupacionDia> ocupacion(@RequestParam(required = false) LocalDate fecha) { return widgets.ocupacion(fecha); }

    @GetMapping("/widgets/ausentismo")
    Ausentismo ausentismo(@RequestParam(required = false) YearMonth mes) { return widgets.ausentismo(mes); }

    @GetMapping("/widgets/seguimiento")
    Seguimiento seguimiento() { return widgets.seguimiento(); }

    @GetMapping("/reportes/servicios")
    List<PorServicio> porServicio(@RequestParam(required = false) YearMonth mes) { return widgets.porServicio(mes); }

    @GetMapping("/widgets/notas")
    List<Nota> notas() { return panel.notas(); }

    @PostMapping("/widgets/notas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void agregar(@Valid @RequestBody NotaRequest r) { panel.agregarNota(r.texto()); }

    @DeleteMapping("/widgets/notas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void borrar(@PathVariable Long id) { panel.borrarNota(id); }
}
