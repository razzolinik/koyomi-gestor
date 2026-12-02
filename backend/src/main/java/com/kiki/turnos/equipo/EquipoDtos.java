package com.kiki.turnos.equipo;

import com.kiki.turnos.comun.Validaciones;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;

public final class EquipoDtos {
    private EquipoDtos() {}

    public record ProfesionalRequest(
            @NotBlank @Size(max = 120) String nombre,
            @NotNull @Pattern(regexp = Validaciones.COLOR, message = "Color inválido") String color,
            boolean activo,
            @NotNull @Size(max = 200) List<@NotNull Long> servicios) {}

    public record ProfesionalResponse(
            Long id, String nombre, String color, boolean activo, boolean tieneUsuario, List<Long> servicios) {}

    public record ServicioRequest(
            @NotBlank @Size(max = 120) String nombre,
            @Min(5) @Max(720) int duracionMin,
            @Min(0) @Max(240) int margenMin,
            @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal precio,
            boolean pideSenia,
            Servicio.SeniaTipo seniaTipo,
            @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal seniaValor,
            boolean reservableOnline,
            boolean activo) {}

    public record ServicioResponse(
            Long id, String nombre, int duracionMin, int margenMin, BigDecimal precio, boolean pideSenia,
            Servicio.SeniaTipo seniaTipo, BigDecimal seniaValor, BigDecimal montoSenia,
            boolean reservableOnline, boolean activo) {
        static ServicioResponse de(Servicio s) {
            return new ServicioResponse(s.getId(), s.getNombre(), s.getDuracionMin(), s.getMargenMin(), s.getPrecio(),
                    s.isPideSenia(), s.getSeniaTipo(), s.getSeniaValor(), s.montoSenia(), s.isReservableOnline(),
                    s.isActivo());
        }
    }

    public record Franja(@Min(1) @Max(7) int diaSemana, @NotNull LocalTime desde, @NotNull LocalTime hasta) {}

    public record HorariosRequest(@NotNull @Size(max = 60) List<@Valid Franja> franjas) {}

    public record HorarioResponse(Long profesionalId, int diaSemana, LocalTime desde, LocalTime hasta) {}

    public record BloqueoRequest(
            Long profesionalId, @NotNull OffsetDateTime inicio, @NotNull OffsetDateTime fin,
            @Size(max = 160) String motivo) {}

    public record BloqueoResponse(
            Long id, Long profesionalId, OffsetDateTime inicio, OffsetDateTime fin, String motivo) {
        static BloqueoResponse de(Bloqueo b) {
            return new BloqueoResponse(b.getId(), b.getProfesionalId(), b.getInicio(), b.getFin(), b.getMotivo());
        }
    }
}
