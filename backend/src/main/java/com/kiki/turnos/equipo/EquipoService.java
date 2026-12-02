package com.kiki.turnos.equipo;

import com.kiki.turnos.comun.ApiException;
import com.kiki.turnos.equipo.EquipoDtos.*;
import com.kiki.turnos.seguridad.Sesion;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

/** Profesionales, servicios, horarios y cierres. Los ve todo el equipo; los cambia el ADMIN. */
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class EquipoService {
    private final ProfesionalRepository profesionales;
    private final ServicioRepository servicios;
    private final ProfesionalServicioRepository relaciones;
    private final HorarioRepository horarios;
    private final BloqueoRepository bloqueos;
    private final Sesion sesion;

    // --- profesionales

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<ProfesionalResponse> profesionales() {
        var porProfesional = relaciones.findByNegocioId(sesion.negocioId()).stream()
                .collect(Collectors.groupingBy(ProfesionalServicio::getProfesionalId,
                        Collectors.mapping(ProfesionalServicio::getServicioId, Collectors.toList())));
        return profesionales.findByNegocioIdOrderById(sesion.negocioId()).stream()
                .map(p -> respuesta(p, porProfesional.getOrDefault(p.getId(), List.of()))).toList();
    }

    @Transactional
    public ProfesionalResponse crearProfesional(ProfesionalRequest r) {
        var p = new Profesional();
        p.setNegocioId(sesion.negocioId());
        return guardar(p, r);
    }

    @Transactional
    public ProfesionalResponse editarProfesional(Long id, ProfesionalRequest r) {
        return guardar(profesional(id), r);
    }

    private ProfesionalResponse guardar(Profesional p, ProfesionalRequest r) {
        p.setNombre(r.nombre().strip());
        p.setColor(r.color());
        p.setActivo(r.activo());
        profesionales.saveAndFlush(p);
        relaciones.borrarDe(p.getNegocioId(), p.getId());
        var ids = new LinkedHashSet<>(r.servicios());
        for (Long servicioId : ids) {
            var ps = new ProfesionalServicio();
            ps.setNegocioId(p.getNegocioId());
            ps.setProfesionalId(p.getId());
            ps.setServicioId(servicio(servicioId).getId());
            relaciones.save(ps);
        }
        return respuesta(p, List.copyOf(ids));
    }

    // --- servicios

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<ServicioResponse> servicios() {
        return servicios.findByNegocioIdOrderById(sesion.negocioId()).stream().map(ServicioResponse::de).toList();
    }

    @Transactional
    public ServicioResponse crearServicio(ServicioRequest r) {
        var s = new Servicio();
        s.setNegocioId(sesion.negocioId());
        return guardar(s, r);
    }

    @Transactional
    public ServicioResponse editarServicio(Long id, ServicioRequest r) { return guardar(servicio(id), r); }

    private ServicioResponse guardar(Servicio s, ServicioRequest r) {
        if (r.pideSenia()) {
            if (r.seniaTipo() == null || r.seniaValor() == null) throw ApiException.regla("Completá la seña");
            if (r.seniaTipo() == Servicio.SeniaTipo.PORCENTAJE) {
                if (r.precio() == null || r.precio().signum() == 0) {
                    throw ApiException.regla("Para pedir un porcentaje, el servicio necesita precio");
                }
                if (r.seniaValor().compareTo(BigDecimal.valueOf(100)) > 0) {
                    throw ApiException.regla("El porcentaje no puede superar 100");
                }
            }
        }
        s.setNombre(r.nombre().strip());
        s.setDuracionMin(r.duracionMin());
        s.setMargenMin(r.margenMin());
        s.setPrecio(r.precio());
        s.setPideSenia(r.pideSenia());
        s.setSeniaTipo(r.pideSenia() ? r.seniaTipo() : null);
        s.setSeniaValor(r.pideSenia() ? r.seniaValor() : null);
        s.setReservableOnline(r.reservableOnline());
        s.setActivo(r.activo());
        return ServicioResponse.de(servicios.saveAndFlush(s));
    }

    // --- horarios

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<HorarioResponse> horarios() {
        return horarios.findByNegocioIdOrderByDiaSemanaAscDesdeAsc(sesion.negocioId()).stream()
                .map(h -> new HorarioResponse(h.getProfesionalId(), h.getDiaSemana(), h.getDesde(), h.getHasta()))
                .toList();
    }

    /** Reemplaza las franjas. Un profesional sin franjas propias usa las del local. */
    @Transactional
    public void guardarHorarios(Long profesionalId, HorariosRequest r) {
        Long negocioId = sesion.negocioId();
        var porDia = r.franjas().stream().sorted(Comparator.comparing(Franja::desde))
                .collect(Collectors.groupingBy(Franja::diaSemana));
        for (var dia : porDia.values()) {
            for (int i = 0; i < dia.size(); i++) {
                if (!dia.get(i).desde().isBefore(dia.get(i).hasta())) {
                    throw ApiException.regla("Cada franja tiene que terminar después de empezar");
                }
                if (i > 0 && dia.get(i).desde().isBefore(dia.get(i - 1).hasta())) {
                    throw ApiException.regla("Hay franjas superpuestas en un mismo día");
                }
            }
        }
        if (profesionalId == null) {
            horarios.borrarDelLocal(negocioId);
        } else {
            profesional(profesionalId);
            horarios.borrarDeProfesional(negocioId, profesionalId);
        }
        for (var f : r.franjas()) {
            var h = new Horario();
            h.setNegocioId(negocioId);
            h.setProfesionalId(profesionalId);
            h.setDiaSemana(f.diaSemana());
            h.setDesde(f.desde());
            h.setHasta(f.hasta());
            horarios.save(h);
        }
    }

    // --- cierres

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<BloqueoResponse> bloqueos(OffsetDateTime desde, OffsetDateTime hasta) {
        return bloqueos.enRango(sesion.negocioId(), desde, hasta).stream().map(BloqueoResponse::de).toList();
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPCION')")
    @Transactional
    public BloqueoResponse crearBloqueo(BloqueoRequest r) {
        if (!r.inicio().isBefore(r.fin())) throw ApiException.regla("El cierre tiene que terminar después de empezar");
        if (r.profesionalId() != null) profesional(r.profesionalId());
        var b = new Bloqueo();
        b.setNegocioId(sesion.negocioId());
        b.setProfesionalId(r.profesionalId());
        b.setInicio(r.inicio());
        b.setFin(r.fin());
        b.setMotivo(r.motivo());
        return BloqueoResponse.de(bloqueos.save(b));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPCION')")
    @Transactional
    public void borrarBloqueo(Long id) {
        bloqueos.delete(bloqueos.findByIdAndNegocioId(id, sesion.negocioId())
                .orElseThrow(() -> ApiException.noEncontrado("El cierre no existe")));
    }

    private Profesional profesional(Long id) {
        return profesionales.findByIdAndNegocioId(id, sesion.negocioId())
                .orElseThrow(() -> ApiException.noEncontrado("El profesional no existe"));
    }

    private Servicio servicio(Long id) {
        return servicios.findByIdAndNegocioId(id, sesion.negocioId())
                .orElseThrow(() -> ApiException.noEncontrado("El servicio no existe"));
    }

    private static ProfesionalResponse respuesta(Profesional p, List<Long> servicios) {
        return new ProfesionalResponse(p.getId(), p.getNombre(), p.getColor(), p.isActivo(), p.getUsuarioId() != null,
                servicios);
    }
}
