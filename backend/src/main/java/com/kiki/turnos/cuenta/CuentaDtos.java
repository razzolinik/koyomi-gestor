package com.kiki.turnos.cuenta;

import com.kiki.turnos.comun.Validaciones;
import com.kiki.turnos.seguridad.Rol;
import jakarta.validation.constraints.*;

/** El rol nunca viene en el registro: quien crea el negocio es ADMIN y al resto lo invita un ADMIN. */
public final class CuentaDtos {
    private CuentaDtos() {}

    public record RegistroRequest(
            @NotBlank @Size(max = 120) String nombre,
            @NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Size(min = 10, max = 72, message = "Entre 10 y 72 caracteres") String password,
            @NotBlank @Size(max = 120) String negocio,
            @NotBlank @Size(max = 40) String rubro,
            @Pattern(regexp = Validaciones.E164, message = Validaciones.E164_MENSAJE) String telefono,
            @NotBlank @Size(max = 60) String zonaHoraria,
            @NotBlank @Size(min = 3, max = 60) @Pattern(regexp = Validaciones.SLUG,
                    message = "Solo minúsculas, números y guiones") String slug) {}

    public record LoginRequest(@NotBlank @Size(max = 160) String email, @NotBlank @Size(max = 72) String password) {}

    public record SesionResponse(Long id, String nombre, String email, Rol rol, Long profesionalId) {}

    public record InvitarRequest(
            @NotBlank @Size(max = 120) String nombre,
            @NotBlank @Email @Size(max = 160) String email,
            @NotNull Rol rol,
            Long profesionalId) {}

    public record InvitacionCreada(UsuarioResponse usuario, String token) {}

    public record InvitacionInfo(String negocio, String nombre, String email) {}

    public record AceptarRequest(
            @NotBlank @Size(max = 64) String token,
            @NotBlank @Size(min = 10, max = 72, message = "Entre 10 y 72 caracteres") String password) {}

    public record CambiarUsuarioRequest(@NotNull Rol rol, boolean activo) {}

    public record UsuarioResponse(Long id, String nombre, String email, Rol rol, boolean activo, boolean pendiente) {
        static UsuarioResponse de(Usuario u) {
            return new UsuarioResponse(u.getId(), u.getNombre(), u.getEmail(), u.getRol(), u.isActivo(),
                    u.getPasswordHash() == null);
        }
    }
}
