package com.kiki.turnos.cliente;

import com.kiki.turnos.comun.Validaciones;
import jakarta.validation.constraints.*;

import java.util.List;
import java.util.Map;

public final class ClienteDtos {
    private ClienteDtos() {}

    public record ClienteRequest(
            @NotBlank @Size(max = 120) String nombre,
            @NotNull @Pattern(regexp = Validaciones.E164, message = Validaciones.E164_MENSAJE) String telefono,
            @Email @Size(max = 160) String email,
            boolean aceptaWhatsapp,
            @Size(max = 30) Map<String, Object> campos,
            @Size(max = 2000) String notas) {}

    public record AtendidoRequest(
            @NotBlank @Size(max = 120) String nombre, @Size(max = 30) Map<String, Object> campos) {}

    public record AtendidoResponse(Long id, String nombre, Map<String, Object> campos) {
        public static AtendidoResponse de(Atendido a) {
            return new AtendidoResponse(a.getId(), a.getNombre(), a.getCampos());
        }
    }

    public record ClienteResponse(
            Long id, String nombre, String telefono, String email, boolean aceptaWhatsapp, Map<String, Object> campos,
            String notas, List<AtendidoResponse> atendidos) {
        public static ClienteResponse de(Cliente c, List<Atendido> atendidos) {
            return new ClienteResponse(c.getId(), c.getNombre(), c.getTelefono(), c.getEmail(), c.isAceptaWhatsapp(),
                    c.getCampos(), c.getNotas(), atendidos.stream().map(AtendidoResponse::de).toList());
        }
    }
}
