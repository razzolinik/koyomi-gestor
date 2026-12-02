package com.kiki.turnos.cuenta;

import com.kiki.turnos.cuenta.CuentaDtos.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuariosController {
    private final EquipoUsuariosService servicio;

    @GetMapping
    List<UsuarioResponse> listar() { return servicio.listar(); }

    @PostMapping
    InvitacionCreada invitar(@Valid @RequestBody InvitarRequest r) { return servicio.invitar(r); }

    @PutMapping("/{id}")
    UsuarioResponse cambiar(@PathVariable Long id, @Valid @RequestBody CambiarUsuarioRequest r) {
        return servicio.cambiar(id, r);
    }
}
