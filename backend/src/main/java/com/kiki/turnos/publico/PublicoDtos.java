package com.kiki.turnos.publico;

import com.kiki.turnos.comun.Validaciones;
import com.kiki.turnos.negocio.CampoDef;
import com.kiki.turnos.negocio.Negocio;
import com.kiki.turnos.pago.EstadoSenia;
import com.kiki.turnos.turno.EstadoTurno;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

public final class PublicoDtos {
    private PublicoDtos() {}

    public record ServicioPublico(Long id, String nombre, int duracionMin, BigDecimal precio, BigDecimal senia,
                                  List<Long> profesionales) {}
    public record ProfesionalPublico(Long id, String nombre) {}
    public record NegocioPublico(
            String nombre, String telefono, String zonaHoraria, Negocio.Acento acento, boolean usaAtendido,
            Map<String, String> vocabulario, List<CampoDef> campos, int anticipacionMaxDias, int seniaVenceMin,
            int seniaHorasDevolucion, List<ServicioPublico> servicios, List<ProfesionalPublico> profesionales) {}

    public record ReservaRequest(
            @NotNull Long servicioId,
            Long profesionalId,
            @NotNull OffsetDateTime inicio,
            @NotBlank @Size(max = 120) String nombre,
            @NotNull @Pattern(regexp = Validaciones.E164, message = Validaciones.E164_MENSAJE) String telefono,
            @Email @Size(max = 160) String email,
            boolean aceptaWhatsapp,
            @Size(max = 120) String atendido,
            @Size(max = 30) Map<String, Object> camposCliente,
            @Size(max = 30) Map<String, Object> camposAtendido,
            @Size(max = 30) Map<String, Object> camposTurno,
            @Size(max = 3000) String captcha) {}

    public record ReservaCreada(String token) {}

    public record ReservaResponse(
            String negocio, String slug, String telefonoNegocio, String zonaHoraria, Negocio.Acento acento,
            String servicio, String profesional, OffsetDateTime inicio, OffsetDateTime fin, EstadoTurno estado,
            EstadoSenia senia, BigDecimal montoSenia, OffsetDateTime seniaVence, int seniaHorasDevolucion,
            boolean cancelable) {}

    public record LinkPago(String link) {}
}
