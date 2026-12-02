package com.kiki.turnos.turno;

import com.kiki.turnos.cliente.ClienteDtos.AtendidoRequest;
import com.kiki.turnos.cliente.ClienteDtos.ClienteRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.OffsetDateTime;
import java.util.Map;

/** Se elige un cliente existente o se manda uno nuevo, para darlo de alta en el mismo paso. */
public record TurnoRequest(
        @NotNull Long profesionalId,
        @NotNull Long servicioId,
        Long clienteId,
        @Valid ClienteRequest clienteNuevo,
        Long atendidoId,
        @Valid AtendidoRequest atendidoNuevo,
        @NotNull OffsetDateTime inicio,
        @Size(max = 2000) String notas,
        @Size(max = 30) Map<String, Object> campos,
        boolean pedirSenia) {}
