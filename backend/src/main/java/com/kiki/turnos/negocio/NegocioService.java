package com.kiki.turnos.negocio;

import com.kiki.turnos.comun.ApiException;
import com.kiki.turnos.negocio.NegocioDtos.*;
import com.kiki.turnos.seguridad.Sesion;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;

@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class NegocioService {
    private final NegocioRepository repo;
    private final Sesion sesion;

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public NegocioResponse ver() { return NegocioResponse.de(actual()); }

    @Transactional
    public NegocioResponse datos(DatosRequest r) {
        if (!ZoneId.getAvailableZoneIds().contains(r.zonaHoraria())) throw ApiException.regla("Zona horaria desconocida");
        var n = actual();
        n.setNombre(r.nombre().strip());
        n.setTelefono(r.telefono());
        n.setZonaHoraria(r.zonaHoraria());
        n.setSlug(r.slug());
        n.setAcento(r.acento());
        return NegocioResponse.de(repo.saveAndFlush(n));
    }

    @Transactional
    public NegocioResponse reserva(ReservaRequest r) {
        var n = actual();
        n.setReservaOnline(r.reservaOnline());
        n.setPoliticaDisponibilidad(r.politicaDisponibilidad());
        n.setIntervaloMin(r.intervaloMin());
        n.setAnticipacionMinHoras(r.anticipacionMinHoras());
        n.setAnticipacionMaxDias(r.anticipacionMaxDias());
        n.setSeniaVenceMin(r.seniaVenceMin());
        n.setSeniaHorasDevolucion(r.seniaHorasDevolucion());
        return NegocioResponse.de(n);
    }

    @Transactional
    public NegocioResponse recordatorios(RecordatoriosRequest r) {
        if (r.recordatoriosActivos() && !r.recordatorio24h() && !r.recordatorio2h()) {
            throw ApiException.regla("Elegí con cuánta anticipación avisar");
        }
        var n = actual();
        n.setRecordatoriosActivos(r.recordatoriosActivos());
        n.setRecordatorio24h(r.recordatorio24h());
        n.setRecordatorio2h(r.recordatorio2h());
        n.setCanal(r.canal());
        n.setGoogleCalendar(r.googleCalendar());
        return NegocioResponse.de(n);
    }

    @Transactional
    public NegocioResponse rubro(RubroRequest r) {
        if (r.campos().stream().map(CampoDef::clave).distinct().count() != r.campos().size()) {
            throw ApiException.regla("Hay campos repetidos");
        }
        if (r.campos().stream().anyMatch(c -> c.tipo() == CampoDef.Tipo.OPCION
                && (c.opciones() == null || c.opciones().isEmpty()))) {
            throw ApiException.regla("Los campos de opciones necesitan al menos una opción");
        }
        var n = actual();
        n.setVocabulario(new HashMap<>(r.vocabulario()));
        n.setCampos(new ArrayList<>(r.campos()));
        n.setUsaAtendido(r.usaAtendido());
        return NegocioResponse.de(n);
    }

    @Transactional
    public NegocioResponse finalizarConfiguracion() {
        var n = actual();
        n.setConfigurado(true);
        return NegocioResponse.de(n);
    }

    private Negocio actual() { return repo.findById(sesion.negocioId()).orElseThrow(); }
}
