package com.kiki.turnos.negocio;

import com.kiki.turnos.comun.Validaciones;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;
import java.util.Map;

public final class NegocioDtos {
    private NegocioDtos() {}

    public record NegocioResponse(
            Long id, String nombre, String rubro, String telefono, String zonaHoraria, String slug,
            Map<String, String> vocabulario, List<CampoDef> campos, boolean usaAtendido, Negocio.Acento acento,
            boolean reservaOnline, Negocio.Politica politicaDisponibilidad, int intervaloMin, int anticipacionMinHoras,
            int anticipacionMaxDias, boolean recordatoriosActivos, boolean recordatorio24h, boolean recordatorio2h,
            Negocio.Canal canal, boolean googleCalendar, int seniaVenceMin, int seniaHorasDevolucion,
            boolean configurado) {
        static NegocioResponse de(Negocio n) {
            return new NegocioResponse(n.getId(), n.getNombre(), n.getRubro(), n.getTelefono(), n.getZonaHoraria(),
                    n.getSlug(), n.getVocabulario(), n.getCampos(), n.isUsaAtendido(), n.getAcento(),
                    n.isReservaOnline(), n.getPoliticaDisponibilidad(), n.getIntervaloMin(), n.getAnticipacionMinHoras(),
                    n.getAnticipacionMaxDias(), n.isRecordatoriosActivos(), n.isRecordatorio24h(), n.isRecordatorio2h(),
                    n.getCanal(), n.isGoogleCalendar(), n.getSeniaVenceMin(), n.getSeniaHorasDevolucion(),
                    n.isConfigurado());
        }
    }

    public record DatosRequest(
            @NotBlank @Size(max = 120) String nombre,
            @Pattern(regexp = Validaciones.E164, message = Validaciones.E164_MENSAJE) String telefono,
            @NotBlank @Size(max = 60) String zonaHoraria,
            @NotBlank @Size(min = 3, max = 60) @Pattern(regexp = Validaciones.SLUG,
                    message = "Solo minúsculas, números y guiones") String slug,
            @NotNull Negocio.Acento acento) {}

    public record ReservaRequest(
            boolean reservaOnline,
            @NotNull Negocio.Politica politicaDisponibilidad,
            @Min(5) @Max(240) int intervaloMin,
            @Min(0) @Max(720) int anticipacionMinHoras,
            @Min(1) @Max(365) int anticipacionMaxDias,
            @Min(5) @Max(1440) int seniaVenceMin,
            @Min(0) @Max(720) int seniaHorasDevolucion) {}

    public record RecordatoriosRequest(
            boolean recordatoriosActivos, boolean recordatorio24h, boolean recordatorio2h,
            @NotNull Negocio.Canal canal, boolean googleCalendar) {}

    public record RubroRequest(
            @NotNull @Size(max = 10) Map<@NotBlank @Size(max = 40) String, @NotBlank @Size(max = 40) String> vocabulario,
            @NotNull @Size(max = 25) List<@Valid CampoDef> campos,
            boolean usaAtendido) {}
}
