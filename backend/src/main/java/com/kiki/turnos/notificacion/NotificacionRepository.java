package com.kiki.turnos.notificacion;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;

public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {
    List<Notificacion> findByNegocioIdAndTurnoIdOrderById(Long negocioId, Long turnoId);

    @Modifying(flushAutomatically = true)
    @Query("""
            update Notificacion n set n.estado = Estado.CANCELADO
            where n.negocioId = :negocioId and n.turnoId = :turnoId and n.estado = Estado.PENDIENTE
            and n.tipo in :tipos""")
    void cancelarPendientes(Long negocioId, Long turnoId, Collection<Notificacion.Tipo> tipos);

    @Query("select n.id from Notificacion n where n.respuesta is not null and n.respuestaProcesadaEn is null")
    List<Long> conRespuestaSinProcesar();

    @Query("""
            select n.estado, count(n) from Notificacion n
            where n.negocioId = :negocioId and n.tipo in :tipos and n.enviarEn between :desde and :hasta
            group by n.estado""")
    List<Object[]> contarPorEstado(Long negocioId, Collection<Notificacion.Tipo> tipos,
                                   OffsetDateTime desde, OffsetDateTime hasta);

    @Query("""
            select n from Notificacion n where n.negocioId = :negocioId and n.estado = Estado.ERROR
            and n.enviarEn > :desde order by n.enviarEn desc""")
    List<Notificacion> conError(Long negocioId, OffsetDateTime desde, Pageable pagina);
}
