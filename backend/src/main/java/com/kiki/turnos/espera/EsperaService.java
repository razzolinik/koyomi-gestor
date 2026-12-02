package com.kiki.turnos.espera;

import com.kiki.turnos.cliente.ClienteRepository;
import com.kiki.turnos.comun.ApiException;
import com.kiki.turnos.equipo.*;
import com.kiki.turnos.negocio.NegocioRepository;
import com.kiki.turnos.seguridad.Sesion;
import com.kiki.turnos.turno.AgendaService;
import com.kiki.turnos.turno.TurnoRepository;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.List;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'RECEPCION')")
public class EsperaService {
    public record EsperaRequest(
            @NotNull Long clienteId, @NotNull Long servicioId, Long profesionalId,
            @NotNull @Size(max = 7) List<@Min(1) @Max(7) Integer> dias,
            LocalTime desde, LocalTime hasta, LocalDate validaHasta, @Size(max = 500) String notas) {}

    public record EsperaResponse(
            Long id, Long clienteId, String cliente, String telefono, Long servicioId, String servicio,
            Long profesionalId, List<Integer> dias, LocalTime desde, LocalTime hasta, LocalDate validaHasta,
            String notas) {
        static EsperaResponse de(ListaEspera e) {
            return new EsperaResponse(e.getId(), e.getCliente().getId(), e.getCliente().getNombre(),
                    e.getCliente().getTelefono(), e.getServicio().getId(), e.getServicio().getNombre(),
                    e.getProfesionalId(), e.getDias(), e.getDesde(), e.getHasta(), e.getValidaHasta(), e.getNotas());
        }
    }

    private final ListaEsperaRepository repo;
    private final ClienteRepository clientes;
    private final ServicioRepository servicios;
    private final ProfesionalRepository profesionales;
    private final ProfesionalServicioRepository relaciones;
    private final TurnoRepository turnos;
    private final NegocioRepository negocios;
    private final Sesion sesion;
    private final Clock reloj;

    @Transactional(readOnly = true)
    public List<EsperaResponse> listar() { return activas().stream().map(EsperaResponse::de).toList(); }

    @Transactional
    public EsperaResponse anotar(EsperaRequest r) {
        Long negocioId = sesion.negocioId();
        var e = new ListaEspera();
        e.setNegocioId(negocioId);
        e.setCliente(clientes.findByIdAndNegocioId(r.clienteId(), negocioId)
                .orElseThrow(() -> ApiException.noEncontrado("El cliente no existe")));
        e.setServicio(servicios.findByIdAndNegocioId(r.servicioId(), negocioId)
                .orElseThrow(() -> ApiException.noEncontrado("El servicio no existe")));
        if (r.profesionalId() != null && profesionales.findByIdAndNegocioId(r.profesionalId(), negocioId).isEmpty()) {
            throw ApiException.noEncontrado("El profesional no existe");
        }
        if (r.desde() != null && r.hasta() != null && !r.desde().isBefore(r.hasta())) {
            throw ApiException.regla("La franja tiene que terminar después de empezar");
        }
        e.setProfesionalId(r.profesionalId());
        e.setDias(r.dias());
        e.setDesde(r.desde());
        e.setHasta(r.hasta());
        e.setValidaHasta(r.validaHasta());
        e.setNotas(r.notas());
        e.setCreadoEn(OffsetDateTime.now(reloj));
        return EsperaResponse.de(repo.save(e));
    }

    @Transactional
    public void quitar(Long id) {
        repo.findByIdAndNegocioId(id, sesion.negocioId())
                .orElseThrow(() -> ApiException.noEncontrado("No está en la lista")).setActiva(false);
    }

    /** A quién ofrecerle el hueco que dejó un turno cancelado: primero quien espera hace más. */
    @Transactional(readOnly = true)
    public List<EsperaResponse> sugerencias(Long turnoId) {
        var t = turnos.buscar(turnoId, sesion.negocioId())
                .orElseThrow(() -> ApiException.noEncontrado("El turno no existe"));
        var zona = negocios.findById(t.getNegocioId()).orElseThrow().zona();
        var inicio = t.getInicio().atZoneSameInstant(zona);
        Long profesionalId = t.getProfesional().getId();
        // Lo que quedó libre de corrido, que puede ser más que lo que duraba el turno cancelado.
        long minutos = turnos.ocupando(t.getNegocioId(), List.of(profesionalId), t.getInicio(),
                        t.getInicio().plusHours(4), AgendaService.OCUPAN).stream()
                .mapToLong(x -> Math.max(0, Duration.between(t.getInicio(), x.getInicio()).toMinutes()))
                .min().orElse(240);
        return activas().stream()
                .filter(e -> e.getServicio().getDuracionMin() <= minutos)
                .filter(e -> e.getProfesionalId() == null || e.getProfesionalId().equals(profesionalId))
                .filter(e -> e.getDias().isEmpty() || e.getDias().contains(inicio.getDayOfWeek().getValue()))
                .filter(e -> e.getDesde() == null || !inicio.toLocalTime().isBefore(e.getDesde()))
                .filter(e -> e.getHasta() == null || inicio.toLocalTime().isBefore(e.getHasta()))
                .filter(e -> e.getValidaHasta() == null || !inicio.toLocalDate().isAfter(e.getValidaHasta()))
                .filter(e -> relaciones.existsByNegocioIdAndProfesionalIdAndServicioId(
                        t.getNegocioId(), profesionalId, e.getServicio().getId()))
                .map(EsperaResponse::de).toList();
    }

    private List<ListaEspera> activas() {
        var n = negocios.findById(sesion.negocioId()).orElseThrow();
        return repo.activas(n.getId(), LocalDate.now(reloj.withZone(n.zona())));
    }
}
