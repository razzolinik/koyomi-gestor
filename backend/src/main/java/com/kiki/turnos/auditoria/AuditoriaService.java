package com.kiki.turnos.auditoria;

import com.kiki.turnos.seguridad.Sesion;
import com.kiki.turnos.seguridad.UsuarioActual;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;

/** Registra en la misma transacción que el cambio: si el cambio no se guarda, el registro tampoco. */
@Service
@RequiredArgsConstructor
public class AuditoriaService {
    private final AuditoriaRepository repo;
    private final Sesion sesion;
    private final Clock reloj;

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(Long negocioId, String entidad, Long entidadId, String accion, Map<String, Object> detalle) {
        var a = new Auditoria();
        a.setNegocioId(negocioId);
        a.setUsuarioId(sesion.opcional().map(UsuarioActual::id).orElse(null));
        a.setEntidad(entidad);
        a.setEntidadId(entidadId);
        a.setAccion(accion);
        a.setDetalle(detalle);
        a.setCreadoEn(OffsetDateTime.now(reloj));
        repo.save(a);
    }
}
