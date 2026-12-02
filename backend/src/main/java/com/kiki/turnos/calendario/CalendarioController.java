package com.kiki.turnos.calendario;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CalendarioController {
    private final CalendarioService servicio;

    @GetMapping("/profesionales/{id}/calendario.ics")
    ResponseEntity<byte[]> profesional(@PathVariable Long id) { return ics(servicio.delProfesional(id), "agenda"); }

    @GetMapping("/turnos/{id}/calendario.ics")
    ResponseEntity<byte[]> turno(@PathVariable Long id) { return ics(servicio.delTurno(id), "turno"); }

    @GetMapping("/publico/reservas/{token}/calendario.ics")
    ResponseEntity<byte[]> reserva(@PathVariable String token) { return ics(servicio.deLaReserva(token), "turno"); }

    private static ResponseEntity<byte[]> ics(String contenido, String nombre) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/calendar;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombre + ".ics\"")
                .body(contenido.getBytes(StandardCharsets.UTF_8));
    }
}
