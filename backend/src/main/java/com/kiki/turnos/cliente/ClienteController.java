package com.kiki.turnos.cliente;

import com.kiki.turnos.cliente.ClienteDtos.*;
import com.kiki.turnos.turno.TurnoResponse;
import com.kiki.turnos.turno.TurnoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ClienteController {
    private final ClienteService servicio;
    private final TurnoService turnos;

    @GetMapping("/clientes")
    List<ClienteResponse> buscar(@RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int pagina) {
        return servicio.buscar(q, pagina);
    }

    @GetMapping("/clientes/{id}")
    ClienteResponse ver(@PathVariable Long id) { return servicio.ver(id); }

    @GetMapping("/clientes/{id}/turnos")
    List<TurnoResponse> turnos(@PathVariable Long id) { return turnos.delCliente(id); }

    @PostMapping("/clientes")
    ClienteResponse crear(@Valid @RequestBody ClienteRequest r) { return servicio.crear(r); }

    @PutMapping("/clientes/{id}")
    ClienteResponse editar(@PathVariable Long id, @Valid @RequestBody ClienteRequest r) { return servicio.editar(id, r); }

    @PostMapping("/clientes/{id}/atendidos")
    AtendidoResponse crearAtendido(@PathVariable Long id, @Valid @RequestBody AtendidoRequest r) {
        return servicio.crearAtendido(id, r);
    }

    @PutMapping("/atendidos/{id}")
    AtendidoResponse editarAtendido(@PathVariable Long id, @Valid @RequestBody AtendidoRequest r) {
        return servicio.editarAtendido(id, r);
    }

    @DeleteMapping("/atendidos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void archivarAtendido(@PathVariable Long id) { servicio.archivarAtendido(id); }
}
